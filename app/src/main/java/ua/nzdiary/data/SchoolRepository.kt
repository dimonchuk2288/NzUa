package ua.nzdiary.data

import org.jsoup.Jsoup
import ua.nzdiary.web.PageDump
import ua.nzdiary.web.SiteFetcher
import ua.nzdiary.web.SiteSession

/** Рядок таблиці або текстовий блок зі сторінки сайту. */
data class DataRow(val cells: List<String>) {
    val text: String get() = cells.joinToString(" · ")
}

/** Збережена сторінка (для діагностики). */
data class Page(val title: String, val url: String, val html: String)

data class Snapshot(
    val grades: List<DataRow>,
    val gradesUrl: String?,
    val semesters: List<Pair<String, String>>,
    val diary: List<DataRow>,
    val schedule: List<DataRow>,
    val pages: List<Page>,
    val newItems: List<String>,
    val error: String?
)

/** Пам'ять між оновленнями, щоб показувати нове в сповіщеннях (тільки в межах запуску). */
object History {
    var grades: Set<String> = emptySet()
}

object SchoolRepository {
    private val GRADES_RE = Regex("оцін|успішн", RegexOption.IGNORE_CASE)
    private val DIARY_RE = Regex("щоденн|домашн", RegexOption.IGNORE_CASE)
    private val SCHEDULE_RE = Regex("розклад", RegexOption.IGNORE_CASE)
    private val SEMESTER_RE = Regex("семестр", RegexOption.IGNORE_CASE)

    fun reset() {
        History.grades = emptySet()
    }

    private fun parseLinks(dump: PageDump): List<Pair<String, String>> =
        dump.links.mapNotNull { line ->
            val idx = line.lastIndexOf(" | ")
            if (idx < 0) null else line.substring(0, idx).trim() to line.substring(idx + 3).trim()
        }

    private fun findLink(links: List<Pair<String, String>>, re: Regex): String? =
        links.firstOrNull { re.containsMatchIn(it.first) }?.second

    private fun tableRows(html: String): List<DataRow> =
        Jsoup.parse(html).select("tr").mapNotNull { tr ->
            val cells = tr.select("th, td").map { it.text().trim() }.filter { it.isNotEmpty() }
            if (cells.isEmpty()) null else DataRow(cells)
        }

    private fun textBlocks(html: String): List<DataRow> =
        Jsoup.parse(html).body().select("*")
            .map { it.ownText().trim() }
            .filter { it.length in 4..400 && it.contains("завдан", ignoreCase = true) }
            .distinct()
            .map { DataRow(listOf(it)) }

    suspend fun loadTable(url: String): List<DataRow> = tableRows(SiteFetcher.fetchPage(url).html)

    suspend fun load(): Snapshot {
        val pages = mutableListOf<Page>()
        try {
            val home = SiteFetcher.fetchPage(SiteSession.cabinetUrl)
            pages += Page("home", SiteSession.cabinetUrl, home.html)

            if (home.html.contains("type=\"password\"", ignoreCase = true)) {
                return Snapshot(
                    emptyList(), null, emptyList(), emptyList(), emptyList(), pages, emptyList(),
                    "Сесія закінчилась. Відкрий ⋮ → «Вийти» і увійди знову."
                )
            }

            val links = parseLinks(home)
            val gradesUrl = findLink(links, GRADES_RE)
            val diaryUrl = findLink(links, DIARY_RE)
            val scheduleUrl = findLink(links, SCHEDULE_RE)

            var grades: List<DataRow> = emptyList()
            var semesters: List<Pair<String, String>> = emptyList()
            if (gradesUrl != null) {
                val g = SiteFetcher.fetchPage(gradesUrl)
                pages += Page("grades", gradesUrl, g.html)
                grades = tableRows(g.html)
                semesters = parseLinks(g).filter { SEMESTER_RE.containsMatchIn(it.first) }
            }

            var diary: List<DataRow> = emptyList()
            if (diaryUrl != null) {
                val d = SiteFetcher.fetchPage(diaryUrl)
                pages += Page("diary", diaryUrl, d.html)
                diary = tableRows(d.html) + textBlocks(d.html)
            }

            var schedule: List<DataRow> = emptyList()
            if (scheduleUrl != null) {
                val s = SiteFetcher.fetchPage(scheduleUrl)
                pages += Page("schedule", scheduleUrl, s.html)
                schedule = tableRows(s.html)
            }

            val current = grades.map { it.text }.toSet()
            val newItems = if (History.grades.isEmpty()) emptyList() else (current - History.grades).toList()
            History.grades = current

            return Snapshot(grades, gradesUrl, semesters, diary, schedule, pages, newItems, null)
        } catch (e: Exception) {
            return Snapshot(
                emptyList(), null, emptyList(), emptyList(), emptyList(), pages, emptyList(),
                e.message ?: "невідома помилка"
            )
        }
    }
}
