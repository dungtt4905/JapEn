package com.funnylanguage.app.data

import com.funnylanguage.app.data.content.ContentSource
import java.io.FileNotFoundException

/** Dữ liệu CHỈ dùng cho test; không nằm trong app. */
object TestContent {
    fun jaWord(key: String, meaning: String = "nghĩa $key") = """
        {"id":"j:$key","word":"$key","kana":"かな","pos":"noun","meaningVi":"$meaning","meaningEn":"test",
         "examples":[{"text":"例 $key","translation":"ví dụ","target":"$key"}]}
    """

    fun enWord(key: String) = """
        {"id":"e:$key","word":"$key","pos":"noun","meaningVi":"nghĩa","meaningEn":"test",
         "collocations":["a $key"],"synonyms":[],"wordFamily":[],
         "examples":[{"text":"A $key.","translation":"ví dụ","target":"$key"}]}
    """

    fun source(
        version: Int,
        jaWords: List<String> = emptyList(),
        enWords: List<String> = emptyList(),
    ) = files(
        mapOf(
            "manifest.json" to """{"version":$version,"files":[
                {"type":"ja_word","path":"ja.json"},{"type":"en_word","path":"en.json"}]}""",
            "ja.json" to """{"items":[${jaWords.joinToString(",")}]}""",
            "en.json" to """{"items":[${enWords.joinToString(",")}]}""",
        )
    )

    fun files(files: Map<String, String>) = ContentSource { files[it] ?: throw FileNotFoundException(it) }
}
