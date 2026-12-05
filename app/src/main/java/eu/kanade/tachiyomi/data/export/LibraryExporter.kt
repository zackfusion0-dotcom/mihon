package eu.kanade.tachiyomi.data.export

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.ResolvableSource
import eu.kanade.tachiyomi.source.online.UriType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import tachiyomi.domain.manga.model.Manga
import tachiyomi.domain.manga.model.MangaUpdate
import tachiyomi.domain.manga.repository.MangaRepository
import tachiyomi.domain.source.repository.SourceRepository
import tachiyomi.domain.source.service.SourceManager
import kotlin.time.Clock
import kotlin.time.Instant

object LibraryExporter {

    data class ExportOptions(
        val includeTitle: Boolean,
        val includeAuthor: Boolean,
        val includeArtist: Boolean,
        val includeSource: Boolean,
        val includeUrl: Boolean,
    ) {
        companion object {
            val default = ExportOptions(
                includeTitle = true,
                includeAuthor = true,
                includeArtist = true,
                includeSource = true,
                includeUrl = true,
            )
        }
    }

    data class ImportPreviewEntry(
        val source: String,
        val url: String,
        val title: String,
        val status: ImportStatus,
    )

    enum class ImportStatus {
        ALREADY_EXISTS,
        NEW,
    }

    suspend fun exportToCsv(
        context: Context,
        uri: Uri,
        favorites: List<Manga>,
        options: ExportOptions,
        onExportComplete: () -> Unit,
    ) {
        withContext(Dispatchers.IO) {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                val csvData = generateCsvData(favorites, options)
                outputStream.write(csvData.toByteArray())
            }
            onExportComplete()
        }
    }

    /**
     * Reads a library CSV and returns a preview of what would be imported.
     * Entries already in the library (matched by source + url) are [ImportStatus.ALREADY_EXISTS]
     * and will be skipped; everything else is [ImportStatus.NEW].
     * Never modifies the database.
     */
    suspend fun importPreview(
        context: Context,
        uri: Uri,
        sourceRepository: SourceRepository,
        mangaRepository: MangaRepository,
    ): List<ImportPreviewEntry> {
        return withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext emptyList()
            val sources = sourceRepository.getSources().first().associateBy { it.name }
            input.buffered().reader().use { reader ->
                reader.readLines()
                    .drop(1)
                    .mapNotNull { parseImportLine(it) }
                    .map { fields ->
                        val sourceName = fields.getOrNull(0) ?: ""
                        val url = fields.getOrNull(1) ?: ""
                        val title = fields.getOrNull(2) ?: ""
                        val source = sources[sourceName]
                        val exists = source?.let {
                            mangaRepository.getMangaByUrlAndSourceId(url, it.id) != null
                        } ?: false
                        ImportPreviewEntry(
                            sourceName,
                            url,
                            title,
                            if (exists) ImportStatus.ALREADY_EXISTS else ImportStatus.NEW,
                        )
                    }
            }
        }
    }

    /**
     * Imports entries marked [ImportStatus.NEW]. Resolves manga details from the source
     * ([ResolvableSource.getManga]) and adds them to the library.
     * Entries that already exist are skipped. Never overwrites or deletes existing manga.
     */
    suspend fun applyImport(
        context: Context,
        entries: List<ImportPreviewEntry>,
        toImportIndices: Set<Int>,
        sourceRepository: SourceRepository,
        sourceManager: SourceManager,
        mangaRepository: MangaRepository,
    ) {
        withContext(Dispatchers.IO) {
            val sources = sourceRepository.getSources().first().associateBy { it.name }
            val now = Clock.System.now()
            entries.withIndex().forEach { (index, entry) ->
                if (index !in toImportIndices) return@forEach
                if (entry.status != ImportStatus.NEW) return@forEach
                val domainSource = sources[entry.source] ?: return@forEach
                val source = sourceManager.getOrStub(domainSource.id)
                if (source !is ResolvableSource) return@forEach
                if (source.getUriType(entry.url) != UriType.Manga) return@forEach
                // Re-check existence to avoid races
                if (mangaRepository.getMangaByUrlAndSourceId(entry.url, source.id) != null) return@forEach
                val smanga = source.getManga(entry.url) ?: return@forEach
                val manga = smanga.toManga(source.id, now)
                val inserted = mangaRepository.insertNetworkManga(listOf(manga))
                inserted.forEach { m ->
                    mangaRepository.update(
                        MangaUpdate(m.id) {
                            favoriteAt = now
                        },
                    )
                }
            }
        }
    }

    private val escapeRequired = listOf("\r", "\n", "\"", ",")

    private fun generateCsvData(favorites: List<Manga>, options: ExportOptions): String {
        val includeTitle = options.includeTitle
        val includeAuthor = options.includeAuthor
        val includeArtist = options.includeArtist
        val includeSource = options.includeSource
        val includeUrl = options.includeUrl

        val columnSize = listOf(includeTitle, includeAuthor, includeArtist, includeSource, includeUrl)
            .count { it }

        val rows = buildList(favorites.size) {
            favorites.forEach { manga ->
                buildList(columnSize) {
                    if (includeTitle) add(manga.title)
                    if (includeAuthor) add(manga.author.orEmpty())
                    if (includeArtist) add(manga.artist.orEmpty())
                    if (includeSource) add(manga.source.toString())
                    if (includeUrl) add(manga.url)
                }.let(::add)
            }
        }
        return rows.joinToString("\r\n") { columns ->
            columns.joinToString(",") { column ->
                if (column.isNullOrBlank()) return@joinToString ""
                if (escapeRequired.any { column.contains(it) }) {
                    column.replace("\"", "\"\"").let { "\"$it\"" }
                } else {
                    column
                }
            }
        }
    }

    private fun parseImportLine(line: String): List<String>? {
        // Minimal CSV parse: split on commas, handling quoted fields
        val fields = splitCsvLine(line)
        if (fields.size < 5) return null
        return fields
    }

    private fun splitCsvLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i += 2
                }
                inQuotes && c == '"' -> {
                    inQuotes = false
                    i++
                }
                c == '"' -> {
                    inQuotes = true
                    i++
                }
                c == ',' && !inQuotes -> {
                    fields.add(current.toString())
                    current.setLength(0)
                    i++
                }
                else -> {
                    current.append(c)
                    i++
                }
            }
        }
        fields.add(current.toString())
        return fields
    }

    private fun SManga.toManga(sourceId: Long, favoriteAt: Instant): Manga = Manga(
        id = -1L,
        source = sourceId,
        lastUpdate = null,
        nextUpdate = null,
        fetchInterval = 0,
        favoriteAt = favoriteAt,
        viewerFlags = 0L,
        chapterFlags = 0L,
        coverLastModified = null,
        url = url,
        title = title,
        artist = artist,
        author = author,
        description = description,
        genre = getGenres(),
        status = status.toLong(),
        thumbnailUrl = thumbnail_url,
        updateStrategy = update_strategy,
        initialized = initialized,
        notes = "",
        memo = JsonObject(emptyMap()),
        archived = false,
    )
}
