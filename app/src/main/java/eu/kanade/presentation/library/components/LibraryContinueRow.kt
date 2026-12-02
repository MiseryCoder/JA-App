package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.tachiyomi.ui.library.LibraryItem
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.ChromeReaderMode
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.domain.manga.model.MangaCover as MangaCoverModel

/**
 * The series of a category that were started and still have chapters left, read most recently first.
 */
fun continueReadingItems(items: List<LibraryItem>, limit: Int = 12): List<LibraryManga> {
    return items
        .asSequence()
        .map { it.libraryManga }
        .filter { it.lastRead != null && it.hasStarted && it.unreadCount > 0 }
        .sortedByDescending { it.lastRead }
        .take(limit)
        .toList()
}

/**
 * A row of cards above the library, one per series being read, to open it or carry on with the next chapter.
 */
@Composable
fun LibraryContinueRow(
    items: List<LibraryManga>,
    onClickManga: (LibraryManga) -> Unit,
    onResume: (LibraryManga) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(MR.strings.library_continue_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.id }) { manga ->
                ContinueCard(
                    manga = manga,
                    onClick = { onClickManga(manga) },
                    onResume = { onResume(manga) },
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(
    manga: LibraryManga,
    onClick: () -> Unit,
    onResume: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(320.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MangaCover.Book(
                modifier = Modifier.height(84.dp),
                data = MangaCoverModel(
                    mangaId = manga.manga.id,
                    sourceId = manga.manga.source,
                    isMangaFavorite = manga.manga.favorite,
                    url = manga.manga.thumbnailUrl,
                    lastModified = manga.manga.coverLastModified,
                ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = manga.manga.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        MR.strings.library_continue_progress,
                        manga.readCount.toInt(),
                        manga.totalChapters.toInt(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LinearProgressIndicator(
                    progress = { readProgressOf(manga.readCount, manga.totalChapters) ?: 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                )
            }
            // Tinted rather than filled: several cards sit side by side, and none should outshout the others
            val readLabel = stringResource(MR.strings.library_continue_read_a11y, manga.manga.title)
            FilledTonalButton(
                onClick = onResume,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .semantics { contentDescription = readLabel },
            ) {
                Icon(
                    imageVector = MaterialSymbols.AutoMirroredRounded.ChromeReaderMode,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(MR.strings.library_continue_read))
            }
        }
    }
}
