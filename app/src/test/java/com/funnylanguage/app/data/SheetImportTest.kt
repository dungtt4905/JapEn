package com.funnylanguage.app.data

import com.funnylanguage.app.data.imports.SheetException
import com.funnylanguage.app.data.imports.SheetImport
import com.funnylanguage.app.data.imports.SheetRow
import com.funnylanguage.app.data.imports.XlsxReader
import com.funnylanguage.app.data.imports.XlsxWriter
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.VocabFormat
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Đọc, ghi file Excel và kiểm tra từng dòng. */
@RunWith(RobolectricTestRunner::class)
class SheetImportTest {
    private fun zip(vararg parts: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            parts.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun read(bytes: ByteArray) = XlsxReader.read(ByteArrayInputStream(bytes))

    private fun rows(vararg cells: List<String>) = cells.mapIndexed { i, row -> SheetRow(i + 1, row) }

    /** Cấu trúc như Excel ghi ra: chuỗi dùng chung, furigana ẩn, chữ nhiều định dạng, ô số, ô bỏ trống. */
    @Test
    fun readsExcelStyleWorkbook() {
        val bytes = zip(
            "xl/workbook.xml" to """<workbook xmlns:r="r"><sheets>
                <sheet name="Hai" sheetId="2" r:id="rId9"/><sheet name="Một" sheetId="1" r:id="rId1"/>
                </sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """<Relationships>
                <Relationship Id="rId1" Target="worksheets/sheet1.xml"/>
                <Relationship Id="rId9" Target="/xl/worksheets/sheet2.xml"/></Relationships>""",
            "xl/sharedStrings.xml" to """<sst>
                <si><t>概念</t><rPh sb="0" eb="2"><t>ガイネン</t></rPh><phoneticPr fontId="1"/></si>
                <si><r><t>khái </t></r><r><rPr><b/></rPr><t xml:space="preserve">niệm</t></r></si>
                <si><t>a &amp; b_x000D_
c</t></si></sst>""",
            "xl/worksheets/sheet1.xml" to "<worksheet><sheetData/></worksheet>",
            "xl/worksheets/sheet2.xml" to """<worksheet><sheetData>
                <row r="1"><c r="A1" t="s"><v>0</v></c><c r="C1" t="s"><v>1</v></c></row>
                <row r="2"><c r="A2" s="1"/></row>
                <row r="4"><c r="A4"><v>5.0</v></c><c r="B4" t="str"><f>A4</f><v>công thức</v></c>
                <c r="C4" t="inlineStr"><is><t>trong ô</t></is></c><c r="D4" t="e"><v>#N/A</v></c>
                <c r="AB4" t="s"><v>2</v></c></row></sheetData></worksheet>""",
        )
        val rows = read(bytes)
        assertEquals(listOf(1, 4), rows.map { it.number })
        assertEquals(listOf("概念", "", "khái niệm"), rows[0].cells)
        assertEquals(listOf("5", "công thức", "trong ô", ""), rows[1].cells.take(4))
        assertEquals(28, rows[1].cells.size)
        assertTrue(rows[1].cells[27].startsWith("a & b"))
    }

    @Test
    fun rejectsFilesThatAreNotXlsx() {
        listOf(ByteArray(0), "Từ,Nghĩa".toByteArray(), zip("word/document.xml" to "<a/>")).forEach {
            assertThrows(SheetException::class.java) { read(it) }
        }
        val broken = zip("xl/workbook.xml" to "<workbook><sheets>", "xl/worksheets/sheet1.xml" to "<x/>")
        assertThrows(SheetException::class.java) { read(broken) }
    }

    /** File mẫu phải nhập được nguyên vẹn, không lỗi dòng nào. */
    @Test
    fun templatesRoundTrip() {
        fun roundTrip(rows: List<List<String>>, name: String): List<SheetRow> {
            val out = ByteArrayOutputStream()
            XlsxWriter.write(out, rows)
            // Giữ lại một bản để kiểm tra thủ công bằng phần mềm bảng tính.
            File("build/templates").apply { mkdirs() }.resolve("$name.xlsx").writeBytes(out.toByteArray())
            return read(out.toByteArray())
        }
        VocabFormat.entries.forEach { format ->
            val template = SheetImport.vocabTemplate(format)
            val result = SheetImport.vocab(roundTrip(template, "mau-${format.name.lowercase()}"), format)
            assertEquals(format.name, emptyList<Any>(), result.errors)
            assertEquals(emptyList<String>(), result.ignoredColumns)
            assertEquals(4, result.items.size)
            // Mọi ví dụ đều đục lỗ được.
            assertTrue(format.name, result.items.all { it.exampleTarget.isNotEmpty() })
        }
        val quiz = SheetImport.quiz(roundTrip(SheetImport.quizTemplate(), "mau-quiz"))
        assertTrue(quiz.errors.isEmpty())
        assertEquals(listOf(0, 1), quiz.items.map { it.answerIndex })
    }

    @Test
    fun onlyWordAndMeaningAreRequired() {
        val result = SheetImport.vocab(
            rows(listOf(" nghĩa ", "TỪ", "Cột lạ"), listOf("trường học", "학교", "x"), listOf("", "", "ghi chú")),
            VocabFormat.OTHER,
        )
        assertEquals(listOf("Cột lạ"), result.ignoredColumns)
        assertTrue(result.errors.isEmpty())
        val word = result.items.single()
        assertEquals("학교" to "trường học", word.word to word.meaningVi)
        assertNull(word.reading)
        assertEquals("", word.example)
    }

    @Test
    fun columnsOutsideTheChosenTypeAreReported() {
        val result = SheetImport.vocab(
            rows(listOf("Từ", "Nghĩa", "Cách đọc"), listOf("概念", "khái niệm", "がいねん")),
            VocabFormat.ENGLISH,
        )
        assertEquals(listOf("Cách đọc"), result.ignoredColumns)
        assertNull(result.items.single().reading)
    }

    @Test
    fun missingColumnsRejectTheFile() {
        val error = assertThrows(SheetException::class.java) {
            SheetImport.vocab(rows(listOf("Từ", "Phiên âm"), listOf("a", "b")), VocabFormat.OTHER)
        }
        assertTrue(error.message!!.contains("Nghĩa"))
        assertThrows(SheetException::class.java) { SheetImport.quiz(emptyList()) }
        assertThrows(SheetException::class.java) {
            SheetImport.vocab(rows(listOf("Từ", "Nghĩa", "từ")), VocabFormat.OTHER)
        }
    }

    @Test
    fun badVocabRowsAreSkippedWithRowNumbers() {
        val result = SheetImport.vocab(
            rows(
                listOf("Từ", "Nghĩa", "Ví dụ", "Từ trong ví dụ"),
                listOf("run", "chạy", "He ran home.", "ran"),
                listOf("walk", ""),
                listOf("Run", "chạy bộ"),
                listOf("eat", "ăn", "She sleeps.", "ate"),
                listOf("art", "nghệ thuật", "Start the engine."),
            ),
            VocabFormat.ENGLISH,
        )
        assertEquals(listOf(3, 4, 5), result.errors.map { it.row })
        assertEquals(listOf("run", "art"), result.items.map { it.word })
        assertEquals("ran", result.items[0].exampleTarget)
        // "art" nằm trong "Start" không phải là từ đó.
        assertEquals("", result.items[1].exampleTarget)
    }

    @Test
    fun badQuizRowsAreSkipped() {
        val header = listOf("Câu hỏi", "A", "B", "C", "D", "Đáp án")
        val result = SheetImport.quiz(
            rows(
                header,
                listOf("q1", "a", "b", "c", "d", "d"),
                listOf("q2", "a", "a", "c", "d", "A"),
                listOf("q3", "a", "b", "c", "d", "E"),
                listOf("q4", "a", "b", "c", "", "A"),
                // Cùng câu, cùng bộ đáp án nhưng xáo thứ tự thì là trùng.
                listOf("q1", "d", "c", "b", "a", "A"),
                // Cùng câu, đáp án khác là câu khác.
                listOf("q1", "a", "b", "c", "e", "A"),
            )
        )
        assertEquals(listOf(3, 4, 5, 6), result.errors.map { it.row })
        assertEquals(listOf(3, 0), result.items.map { it.answerIndex })
    }

    @Test
    fun locateKeepsFuriganaAndWholeLatinWords() {
        assertEquals("概念{がいねん}", Furigana.locate("新{あたら}しい概念{がいねん}を学{まな}ぶ。", "概念"))
        assertEquals("学{まな}ぶ", Furigana.locate("概念を学{まな}ぶ。", "学ぶ"))
        assertEquals("Allocate", Furigana.locate("Allocate funds.", "allocate"))
        assertEquals("art", Furigana.locate("Start the art show.", "art"))
        assertEquals("학교", Furigana.locate("저는 학교에 가요.", "학교"))
        assertNull(Furigana.locate("Start now.", "art"))
        assertNull(Furigana.locate("abc", " "))
    }
}
