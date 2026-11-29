package com.funnylanguage.app.data.imports

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler

/** Lỗi của cả file; [message] hiện thẳng cho người dùng. */
class SheetException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Một dòng của bảng tính; [number] là số dòng như Excel hiển thị (từ 1). */
data class SheetRow(val number: Int, val cells: List<String>)

/** Đọc sheet đầu tiên của file .xlsx. Chỉ lấy chữ; định dạng, công thức và furigana ẩn bị bỏ qua. */
object XlsxReader {
    private const val MAX_PART_BYTES = 20 * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 40 * 1024 * 1024
    private const val MAX_ROWS = 20_000
    private const val MAX_COLUMNS = 200
    private const val WORKBOOK = "xl/workbook.xml"
    private const val RELATIONS = "xl/_rels/workbook.xml.rels"
    private const val STRINGS = "xl/sharedStrings.xml"
    private const val NOT_XLSX = "Đây không phải file Excel .xlsx đọc được. Hãy lưu file dạng .xlsx rồi chọn lại."

    fun read(input: InputStream): List<SheetRow> {
        val parts = unzip(input)
        val workbook = parts[WORKBOOK] ?: throw SheetException(NOT_XLSX)
        return try {
            val sheet = parts[firstSheet(workbook, parts[RELATIONS])] ?: throw SheetException(NOT_XLSX)
            rows(sheet, parts[STRINGS]?.let(::sharedStrings).orEmpty())
        } catch (e: SAXException) {
            throw SheetException("File Excel bị hỏng.", e)
        }
    }

    /** Chỉ giữ các phần XML cần đọc, có giới hạn kích thước để file bất thường không làm đầy bộ nhớ. */
    private fun unzip(input: InputStream): Map<String, ByteArray> {
        val parts = HashMap<String, ByteArray>()
        var total = 0
        try {
            val zip = ZipInputStream(input)
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.removePrefix("/")
                val wanted = name == WORKBOOK || name == RELATIONS || name == STRINGS ||
                    (name.startsWith("xl/worksheets/") && name.endsWith(".xml"))
                if (!wanted) continue
                val out = ByteArrayOutputStream()
                while (true) {
                    val read = zip.read(buffer)
                    if (read < 0) break
                    total += read
                    if (out.size() + read > MAX_PART_BYTES || total > MAX_TOTAL_BYTES) {
                        throw SheetException("File quá lớn. Hãy chia thành nhiều file nhỏ hơn.")
                    }
                    out.write(buffer, 0, read)
                }
                parts[name] = out.toByteArray()
            }
        } catch (e: IOException) {
            throw SheetException(NOT_XLSX, e)
        } catch (e: IllegalArgumentException) {
            throw SheetException(NOT_XLSX, e)
        }
        return parts
    }

    private fun parse(bytes: ByteArray, handler: DefaultHandler) {
        SAXParserFactory.newInstance().newSAXParser().parse(ByteArrayInputStream(bytes), handler)
    }

    /** Tên thẻ không kèm tiền tố không gian tên. */
    private fun tag(localName: String?, qName: String?): String =
        (if (qName.isNullOrEmpty()) localName.orEmpty() else qName).substringAfter(':')

    private abstract class Handler : DefaultHandler() {
        // File Excel không cần thực thể ngoài.
        override fun resolveEntity(publicId: String?, systemId: String?) =
            InputSource(ByteArrayInputStream(ByteArray(0)))
    }

    private fun firstSheet(workbook: ByteArray, relations: ByteArray?): String {
        var id: String? = null
        parse(workbook, object : Handler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes) {
                if (id != null || tag(localName, qName) != "sheet") return
                id = (0 until attributes.length)
                    .firstOrNull { attributes.getQName(it).endsWith(":id") }
                    ?.let(attributes::getValue)
            }
        })
        var target: String? = null
        if (relations != null) {
            parse(relations, object : Handler() {
                override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes) {
                    if (tag(localName, qName) == "Relationship" && attributes.getValue("Id") == id) {
                        target = attributes.getValue("Target")
                    }
                }
            })
        }
        val path = target ?: return "xl/worksheets/sheet1.xml"
        return if (path.startsWith("/")) path.removePrefix("/") else "xl/$path"
    }

    private fun sharedStrings(bytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        parse(bytes, object : Handler() {
            private val text = StringBuilder()
            private var inText = false

            /** Furigana mà Excel tiếng Nhật tự chèn vào ô; không phải nội dung của ô. */
            private var phonetic = 0

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes) {
                when (tag(localName, qName)) {
                    "si" -> text.clear()
                    "rPh" -> phonetic++
                    "t" -> inText = phonetic == 0
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inText) text.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tag(localName, qName)) {
                    "t" -> inText = false
                    "rPh" -> phonetic--
                    "si" -> strings += unescape(text.toString())
                }
            }
        })
        return strings
    }

    private fun rows(bytes: ByteArray, strings: List<String>): List<SheetRow> {
        val rows = mutableListOf<SheetRow>()
        parse(bytes, object : Handler() {
            private var rowNumber = 0
            private var cells = sortedMapOf<Int, String>()
            private var column = -1
            private var type = ""
            private val text = StringBuilder()
            private var inValue = false
            private var phonetic = 0

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes) {
                when (tag(localName, qName)) {
                    "row" -> {
                        rowNumber = attributes.getValue("r")?.toIntOrNull() ?: (rowNumber + 1)
                        cells = sortedMapOf()
                        column = -1
                    }

                    "c" -> {
                        column = attributes.getValue("r")?.let(::columnOf) ?: (column + 1)
                        type = attributes.getValue("t").orEmpty()
                        text.clear()
                    }

                    "rPh" -> phonetic++
                    "v" -> inValue = true
                    "t" -> inValue = phonetic == 0
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inValue) text.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (tag(localName, qName)) {
                    "v", "t" -> inValue = false
                    "rPh" -> phonetic--
                    "c" -> {
                        val value = cellValue(type, text.toString(), strings)
                        if (column in 0 until MAX_COLUMNS && value.isNotBlank()) cells[column] = value
                    }

                    "row" -> if (cells.isNotEmpty()) {
                        if (rows.size >= MAX_ROWS) throw SheetException("File có quá $MAX_ROWS dòng.")
                        rows += SheetRow(rowNumber, List(cells.lastKey() + 1) { cells[it].orEmpty() })
                    }
                }
            }
        })
        return rows
    }

    private fun cellValue(type: String, raw: String, strings: List<String>): String = when (type) {
        "s" -> raw.trim().toIntOrNull()?.let(strings::getOrNull).orEmpty()
        "inlineStr", "str" -> unescape(raw)
        "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
        // Ô lỗi công thức (#N/A, #REF!) coi như trống.
        "e" -> ""
        // Số: 5.0 thành 5.
        else -> raw.trim().toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: raw
    }

    /** "AB12" → 27. */
    private fun columnOf(reference: String): Int {
        var column = 0
        for (char in reference) {
            if (char !in 'A'..'Z') break
            column = column * 26 + (char - 'A' + 1)
            if (column > MAX_COLUMNS) break
        }
        return column - 1
    }

    private val escaped = Regex("_x([0-9A-Fa-f]{4})_")

    /** Excel ghi ký tự điều khiển dạng _x000D_. */
    private fun unescape(text: String): String =
        escaped.replace(text) { it.groupValues[1].toInt(16).toChar().toString() }
            .replace("\r\n", "\n").replace('\r', '\n')
}

/** Ghi một file .xlsx tối thiểu gồm một sheet, dòng đầu in đậm. Dùng cho file mẫu. */
object XlsxWriter {
    fun write(output: OutputStream, rows: List<List<String>>) {
        ZipOutputStream(output).use { zip ->
            fun part(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write("$HEADER$xml".toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            part(
                "[Content_Types].xml",
                """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
                    """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
                    """<Default Extension="xml" ContentType="application/xml"/>""" +
                    """<Override PartName="/xl/workbook.xml" ContentType="$OFFICE.sheet.main+xml"/>""" +
                    """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="$OFFICE.worksheet+xml"/>""" +
                    """<Override PartName="/xl/styles.xml" ContentType="$OFFICE.styles+xml"/>""" +
                    "</Types>",
            )
            part(
                "_rels/.rels",
                """<Relationships xmlns="$PACKAGE_RELATIONS">""" +
                    """<Relationship Id="rId1" Type="$RELATIONS/officeDocument" Target="xl/workbook.xml"/>""" +
                    "</Relationships>",
            )
            part(
                "xl/workbook.xml",
                """<workbook xmlns="$MAIN" xmlns:r="$RELATIONS">""" +
                    """<sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            )
            part(
                "xl/_rels/workbook.xml.rels",
                """<Relationships xmlns="$PACKAGE_RELATIONS">""" +
                    """<Relationship Id="rId1" Type="$RELATIONS/worksheet" Target="worksheets/sheet1.xml"/>""" +
                    """<Relationship Id="rId2" Type="$RELATIONS/styles" Target="styles.xml"/>""" +
                    "</Relationships>",
            )
            // Kiểu 1: chữ đậm. Mọi ô là dạng văn bản để Excel không tự đổi nội dung người dùng gõ.
            part(
                "xl/styles.xml",
                """<styleSheet xmlns="$MAIN">""" +
                    """<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font>""" +
                    """<font><b/><sz val="11"/><name val="Calibri"/></font></fonts>""" +
                    """<fills count="2"><fill><patternFill patternType="none"/></fill>""" +
                    """<fill><patternFill patternType="gray125"/></fill></fills>""" +
                    """<borders count="1"><border/></borders>""" +
                    """<cellStyleXfs count="1"><xf/></cellStyleXfs>""" +
                    """<cellXfs count="2"><xf numFmtId="49" applyNumberFormat="1"/>""" +
                    """<xf numFmtId="49" fontId="1" applyFont="1" applyNumberFormat="1"/></cellXfs>""" +
                    "</styleSheet>",
            )
            val width = rows.maxOfOrNull { it.size } ?: 1
            val sheet = StringBuilder("""<worksheet xmlns="$MAIN">""")
                .append("""<cols><col min="1" max="$width" width="22" style="0" customWidth="1"/></cols><sheetData>""")
            rows.forEachIndexed { r, row ->
                sheet.append("""<row r="${r + 1}">""")
                row.forEachIndexed { c, value ->
                    val style = if (r == 0) 1 else 0
                    sheet.append("""<c r="${columnName(c)}${r + 1}" s="$style" t="inlineStr">""")
                        .append("""<is><t xml:space="preserve">${escape(value)}</t></is></c>""")
                }
                sheet.append("</row>")
            }
            part("xl/worksheets/sheet1.xml", sheet.append("</sheetData></worksheet>").toString())
        }
    }

    private fun columnName(index: Int): String =
        if (index < 26) "${'A' + index}" else columnName(index / 26 - 1) + columnName(index % 26)

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private const val HEADER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
    private const val MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val RELATIONS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val PACKAGE_RELATIONS = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val OFFICE = "application/vnd.openxmlformats-officedocument.spreadsheetml"
}
