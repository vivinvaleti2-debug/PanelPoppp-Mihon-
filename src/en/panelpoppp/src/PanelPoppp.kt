package eu.kanade.tachiyomi.extension.en.panelpoppp

import android.util.Base64
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.*
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Headers
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject

class PanelPoppp : HttpSource() {

    override val name = "PanelPoppp"
    override val baseUrl = "https://ssjfdvdfrtwghrenjhgk.supabase.co"
    override val lang = "en"
    override val supportsLatest = true

    private val apiKey = "sb_publishable_HTnOHyE-bMqzPpmkBESqUw_rMB2Wp-H"

    override fun headersBuilder(): Headers.Builder =
        super.headersBuilder()
            .add("apikey", apiKey)
            .add("Authorization", "Bearer $apiKey")

    private fun comicsUrl(page: Int = 1): String =
        "$baseUrl/rest/v1/comics?select=*&order=created_at.desc&limit=20&offset=${(page - 1) * 20}"

    override fun popularMangaRequest(page: Int) = GET(comicsUrl(page), headers)

    override fun latestUpdatesRequest(page: Int) = GET(comicsUrl(page), headers)

    override fun searchMangaRequest(
        page: Int,
        query: String,
        filters: FilterList
    ) = GET(
        "$baseUrl/rest/v1/comics?select=*&title=ilike.*${query}*&order=created_at.desc&limit=20&offset=${(page - 1) * 20}",
        headers
    )

    private fun parseComics(response: Response): MangasPage {
        val array = JSONArray(response.body!!.string())
        val mangas = (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            SManga.create().apply {
                title = item.optString("title")
                url = "/${item.optLong("id")}"
                thumbnail_url = item.optString("cover_url").takeIf { it.isNotBlank() }
            }
        }
        return MangasPage(mangas, mangas.size == 20)
    }

    override fun popularMangaParse(response: Response) = parseComics(response)

    override fun latestUpdatesParse(response: Response) = parseComics(response)

    override fun searchMangaParse(response: Response) = parseComics(response)

    override fun mangaDetailsRequest(manga: SManga) =
        GET("$baseUrl/rest/v1/comics?id=eq.${manga.url.removePrefix("/")}&select=*", headers)

    override fun mangaDetailsParse(response: Response): SManga {
        val item = JSONArray(response.body!!.string()).getJSONObject(0)
        return SManga.create().apply {
            title = item.optString("title")
            description = item.optString("description")
            thumbnail_url = item.optString("cover_url")
            genre = item.optString("genre")
            status = SManga.COMPLETED
        }
    }

    override fun chapterListRequest(manga: SManga) =
        GET("$baseUrl/rest/v1/comics?id=eq.${manga.url.removePrefix("/")}&select=*", headers)

    override fun chapterListParse(response: Response): List<SChapter> {
        val item = JSONArray(response.body!!.string()).getJSONObject(0)
        return listOf(
            SChapter.create().apply {
                url = "/${item.optLong("id")}"
                name = "Read comic"
                date_upload = 0L
                chapter_number = 1f
            }
        )
    }

    override fun pageListRequest(chapter: SChapter) =
        GET("$baseUrl/rest/v1/comics?id=eq.${chapter.url.removePrefix("/")}&select=pages", headers)

    override fun pageListParse(response: Response): List<Page> {
        val item = JSONArray(response.body!!.string()).getJSONObject(0)
        val pagesValue = item.get("pages")
        val pages = if (pagesValue is JSONArray) {
            pagesValue
        } else {
            JSONArray(pagesValue.toString())
        }

        return (0 until pages.length()).map { i ->
            Page(i, pages.getString(i), pages.getString(i))
        }
    }

    override fun imageUrlParse(response: Response): String =
        throw UnsupportedOperationException()
}
