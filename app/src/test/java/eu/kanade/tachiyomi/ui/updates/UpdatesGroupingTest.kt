package eu.kanade.tachiyomi.ui.updates

import eu.kanade.presentation.updates.UpdatesUiModel
import eu.kanade.tachiyomi.data.download.model.Download
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.updates.model.UpdatesWithRelations

class UpdatesGroupingTest {

    private val today = LocalDate(2026, 12, 3)
    private val yesterday = LocalDate(2026, 12, 2)

    @Test
    fun `consecutive chapters of the same manga group within a date`() {
        val first = chapter(6, manga = 1, date = today)
        val second = chapter(5, manga = 1, date = today, selected = true)
        val other = chapter(4, manga = 2, date = today)
        val third = chapter(3, manga = 1, date = today)
        val yesterdayChapter = chapter(2, manga = 1, date = yesterday)

        val state = stateOf(first, second, other, third, yesterdayChapter)

        assertEquals(
            listOf(
                UpdatesUiModel.Header(today),
                UpdatesUiModel.Group(listOf(first, second), "group-1-2026-12-03"),
                UpdatesUiModel.Group(listOf(other), "group-2-2026-12-03"),
                UpdatesUiModel.Group(listOf(third), "group-1-2026-12-03"),
                UpdatesUiModel.Header(yesterday),
                UpdatesUiModel.Group(listOf(yesterdayChapter), "group-1-2026-12-02"),
            ),
            state.getUiModel(),
        )
        assertEquals(listOf(second), state.selected)
    }

    @Test
    fun `different manga never merge`() {
        val mangaOne = chapter(3, manga = 1, date = today)
        val mangaTwo = chapter(2, manga = 2, date = today)
        val mangaOneAgain = chapter(1, manga = 1, date = today)

        val groups = stateOf(mangaOne, mangaTwo, mangaOneAgain)
            .getUiModel()
            .filterIsInstance<UpdatesUiModel.Group>()

        assertEquals(3, groups.size)
        assertEquals(listOf("group-1-2026-12-03", "group-2-2026-12-03", "group-1-2026-12-03"), groups.map { it.id })
    }

    @Test
    fun `same manga across different dates stays separate`() {
        val todayChapter = chapter(2, manga = 1, date = today)
        val yesterdayChapter = chapter(1, manga = 1, date = yesterday)

        assertEquals(
            listOf(
                UpdatesUiModel.Header(today),
                UpdatesUiModel.Group(listOf(todayChapter), "group-1-2026-12-03"),
                UpdatesUiModel.Header(yesterday),
                UpdatesUiModel.Group(listOf(yesterdayChapter), "group-1-2026-12-02"),
            ),
            stateOf(todayChapter, yesterdayChapter).getUiModel(),
        )
    }

    @Test
    fun `a newer chapter joins the existing group and keeps its id`() {
        val middle = chapter(2, manga = 1, date = today)
        val oldest = chapter(1, manga = 1, date = today)
        val before = stateOf(middle, oldest)

        val after = stateOf(chapter(3, manga = 1, date = today), middle, oldest)

        val beforeGroup = before.getUiModel().filterIsInstance<UpdatesUiModel.Group>().single()
        val afterGroup = after.getUiModel().filterIsInstance<UpdatesUiModel.Group>().single()

        assertEquals(beforeGroup.id, afterGroup.id)
        assertEquals("group-1-2026-12-03", afterGroup.id)
        assertEquals(3, afterGroup.chapters.size)
    }

    @Test
    fun `group id is derived from manga id and date`() {
        val group = stateOf(chapter(1, manga = 42, date = today))
            .getUiModel()
            .filterIsInstance<UpdatesUiModel.Group>()
            .single()

        assertEquals("group-42-2026-12-03", group.id)
    }

    @Test
    fun `grouping disabled produces the flat list`() {
        val first = chapter(2, manga = 1, date = today)
        val second = chapter(1, manga = 1, date = today)

        val flat = stateOf(first, second, groupByManga = false).getUiModel()

        assertEquals(
            listOf(
                UpdatesUiModel.Header(today),
                UpdatesUiModel.Item(first),
                UpdatesUiModel.Item(second),
            ),
            flat,
        )
        assertTrue(flat.none { it is UpdatesUiModel.Group })
    }

    private fun stateOf(
        vararg chapters: UpdatesItem,
        groupByManga: Boolean = true,
    ): UpdatesViewModel.State {
        return UpdatesViewModel.State(
            items = chapters.toList(),
            groupByManga = groupByManga,
        )
    }

    private fun chapter(
        id: Long,
        manga: Long,
        date: LocalDate,
        selected: Boolean = false,
    ): UpdatesItem {
        val update = mockk<UpdatesWithRelations> {
            every { chapterId } returns id
            every { mangaId } returns manga
            every { dateFetch } returns date.atStartOfDayIn(TimeZone.currentSystemDefault())
        }
        return UpdatesItem(
            update = update,
            downloadStateProvider = { Download.State.NOT_DOWNLOADED },
            downloadProgressProvider = { 0 },
            selected = selected,
        )
    }
}
