package com.sonora.music.ui.screens.analytics

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.sonora.music.R
import com.sonora.music.ui.components.ExpressiveFlowerShape
import com.sonora.music.ui.components.ExpressiveSectionHeader
import com.sonora.music.ui.components.expressiveConnectedShape
import com.sonora.music.ui.theme.LocalSonoraSpacing

private enum class HubCardStyle {
    COLLAGE,
    SINGLE_COVER,
    FLOWER_ARTIST,
    GENRE_CAPSULES,
}

private data class WrappedVisualCard(
    val title: String,
    val subtitle: String,
    val slideIndex: Int,
    val style: HubCardStyle,
    val coverUrls: List<String> = emptyList(),
    val icon: ImageVector = Icons.Rounded.AutoAwesome,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappedHubScreen(
    onBack: () -> Unit,
    onOpenStory: (initialSlide: Int) -> Unit,
    onOpenArtist: (String) -> Unit = {},
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val wrapped = uiState.wrappedSummary
    val spacing = LocalSonoraSpacing.current
    val scheme = MaterialTheme.colorScheme

    if (wrapped == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Button(onClick = onBack) { Text("Kembali") }
        }
        return
    }

    val topSong = wrapped.topSongs.firstOrNull()
    val topArtist = wrapped.topArtists.firstOrNull()
    val topGenre = wrapped.topGenres.firstOrNull()
    val artistCover = wrapped.topSongs.firstOrNull {
        topArtist != null && it.song.artist.equals(topArtist.name, ignoreCase = true)
    }?.song?.thumbnailUrl ?: topSong?.song?.thumbnailUrl
    val collageCovers = wrapped.topSongs.mapNotNull { it.song.thumbnailUrl }.distinct().take(4)

    val visualCards = listOf(
        WrappedVisualCard(
            title = "Story ${wrapped.year}",
            subtitle = "Putar ulang",
            slideIndex = 0,
            style = HubCardStyle.COLLAGE,
            coverUrls = collageCovers,
        ),
        WrappedVisualCard(
            title = "Lagu #1",
            subtitle = topSong?.song?.title ?: "-",
            slideIndex = 5,
            style = HubCardStyle.SINGLE_COVER,
            coverUrls = listOfNotNull(topSong?.song?.thumbnailUrl),
        ),
        WrappedVisualCard(
            title = "Artis #1",
            subtitle = topArtist?.name ?: "-",
            slideIndex = 3,
            style = HubCardStyle.FLOWER_ARTIST,
            coverUrls = listOfNotNull(artistCover),
        ),
        WrappedVisualCard(
            title = topGenre?.genre ?: "Pop",
            subtitle = "Genre Kesukaan",
            slideIndex = 2,
            style = HubCardStyle.GENRE_CAPSULES,
            icon = Icons.Rounded.Equalizer,
        ),
        WrappedVisualCard(
            title = "Top 5 Lagu",
            subtitle = "${wrapped.topSongs.take(5).size} lagu",
            slideIndex = 6,
            style = HubCardStyle.SINGLE_COVER,
            coverUrls = listOfNotNull(
                wrapped.topSongs.getOrNull(1)?.song?.thumbnailUrl ?: topSong?.song?.thumbnailUrl,
            ),
        ),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sonora_logo),
                            contentDescription = "Sonora",
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "${wrapped.year} Recap",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Compact Visual Header Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = remember { ExpressiveFlowerShape(petals = 12, amplitudeRatio = 0.08f) },
                        color = scheme.tertiaryContainer,
                        modifier = Modifier.size(62.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${wrapped.year}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = scheme.onTertiaryContainer,
                            )
                        }
                    }

                    Button(
                        onClick = { onOpenStory(0) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                        ),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Story", fontWeight = FontWeight.ExtraBold)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "${wrapped.totalMinutes}m",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // 2. Varied Photo-Rich Shortcut Cards
            item {
                val fallbackColors = listOf(
                    scheme.primaryContainer to scheme.onPrimaryContainer,
                    scheme.tertiaryContainer to scheme.onTertiaryContainer,
                    scheme.secondaryContainer to scheme.onSecondaryContainer,
                )
                val flowerShape = remember { ExpressiveFlowerShape(petals = 10, amplitudeRatio = 0.08f) }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(visualCards) { idx, card ->
                        val (bg, fg) = fallbackColors[idx % fallbackColors.size]
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = bg,
                            modifier = Modifier
                                .width(142.dp)
                                .height(176.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .clickable { onOpenStory(card.slideIndex) },
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                when (card.style) {
                                    HubCardStyle.COLLAGE -> {
                                        if (card.coverUrls.isNotEmpty()) {
                                            Column(modifier = Modifier.fillMaxSize()) {
                                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                    AsyncImage(
                                                        model = card.coverUrls.getOrNull(0),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                    )
                                                    AsyncImage(
                                                        model = card.coverUrls.getOrNull(1) ?: card.coverUrls.getOrNull(0),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                    )
                                                }
                                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                                    AsyncImage(
                                                        model = card.coverUrls.getOrNull(2) ?: card.coverUrls.getOrNull(0),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                    )
                                                    AsyncImage(
                                                        model = card.coverUrls.getOrNull(3) ?: card.coverUrls.getOrNull(1) ?: card.coverUrls.getOrNull(0),
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HubCardStyle.SINGLE_COVER -> {
                                        card.coverUrls.firstOrNull()?.let { url ->
                                            AsyncImage(
                                                model = url,
                                                contentDescription = card.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }

                                    HubCardStyle.FLOWER_ARTIST -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(top = 14.dp),
                                            contentAlignment = Alignment.TopCenter,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(102.dp)
                                                    .clip(flowerShape)
                                                    .background(scheme.tertiary),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                val url = card.coverUrls.firstOrNull()
                                                if (!url.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = url,
                                                        contentDescription = card.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = scheme.onTertiary,
                                                        modifier = Modifier.size(40.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    HubCardStyle.GENRE_CAPSULES -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            wrapped.topGenres.take(3).forEachIndexed { gIdx, g ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth((1f - gIdx * 0.22f).coerceAtLeast(0.42f))
                                                        .height(14.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (gIdx == 0) scheme.primary
                                                            else scheme.onPrimaryContainer.copy(alpha = 0.28f),
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                }

                                val usesDarkScrim = card.style == HubCardStyle.COLLAGE || card.style == HubCardStyle.SINGLE_COVER
                                if (usesDarkScrim) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                                                ),
                                            ),
                                    )
                                }

                                val textTint = if (usesDarkScrim) Color.White else fg
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp),
                                ) {
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = textTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = card.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textTint.copy(alpha = 0.84f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. 3 Short Visual Pill Badges
            item {
                val badges = listOf(
                    Icons.Rounded.AutoAwesome to wrapped.personaTitle.substringBefore(" •"),
                    Icons.Rounded.Schedule to wrapped.peakTimeSlot.substringBefore(" ("),
                    Icons.Rounded.LocalFireDepartment to "${wrapped.streakDays} hari aktif",
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(badges) { idx, (icon, label) ->
                        val bg = when (idx % 3) {
                            0 -> scheme.primaryContainer
                            1 -> scheme.secondaryContainer
                            else -> scheme.tertiaryContainer
                        }
                        val fg = when (idx % 3) {
                            0 -> scheme.onPrimaryContainer
                            1 -> scheme.onSecondaryContainer
                            else -> scheme.onTertiaryContainer
                        }
                        Surface(
                            shape = CircleShape,
                            color = bg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fg,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Visual Summary Card Preview
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { onOpenStory(7) },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AsyncImage(
                            model = topSong?.song?.thumbnailUrl,
                            contentDescription = topSong?.song?.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(scheme.surface),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = topSong?.song?.title ?: "-",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = scheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${topArtist?.name ?: "-"} · ${topGenre?.genre ?: "Pop"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = scheme.primary,
                        ) {
                            Box(modifier = Modifier.padding(11.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Bagikan Kartu",
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 5. Visual Strip: Top 5 Songs
            if (wrapped.topSongs.isNotEmpty()) {
                item {
                    val songQueue = wrapped.topSongs.map { it.song }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpressiveSectionHeader(
                            title = "Lagu Teratas",
                            badge = "Top 5",
                            modifier = Modifier.padding(horizontal = spacing.spaceLg),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(wrapped.topSongs.take(5)) { idx, stat ->
                                Column(
                                    modifier = Modifier
                                        .width(124.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { viewModel.playSong(stat.song, songQueue) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(124.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(scheme.surfaceContainerHigh),
                                    ) {
                                        AsyncImage(
                                            model = stat.song.thumbnailUrl,
                                            contentDescription = stat.song.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp),
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Black,
                                                color = scheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = stat.song.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${stat.playCount}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Visual Strip: Top 5 Artists
            if (wrapped.topArtists.isNotEmpty()) {
                item {
                    val flowerShape = remember { ExpressiveFlowerShape(petals = 10, amplitudeRatio = 0.08f) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpressiveSectionHeader(
                            title = "Artis Teratas",
                            badge = "Top 5",
                            modifier = Modifier.padding(horizontal = spacing.spaceLg),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(wrapped.topArtists.take(5)) { idx, artist ->
                                val cover = wrapped.topSongs.firstOrNull {
                                    it.song.artist.equals(artist.name, ignoreCase = true)
                                }?.song?.thumbnailUrl
                                Column(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clickable { onOpenArtist(artist.name) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(if (idx == 0) flowerShape else CircleShape)
                                            .background(scheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!cover.isNullOrBlank()) {
                                            AsyncImage(
                                                model = cover,
                                                contentDescription = artist.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = scheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "#${idx + 1} ${artist.name}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Statistik 2026 (3 Color-Blocked Boxes)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.spaceLg),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HubStatBox(
                        modifier = Modifier.weight(1f),
                        value = "${wrapped.totalMinutes}",
                        label = "Menit",
                        bg = scheme.surfaceContainerHigh,
                        fg = scheme.onSurface,
                    )
                    HubStatBox(
                        modifier = Modifier.weight(1f),
                        value = "${wrapped.totalPlays}",
                        label = "Putaran",
                        bg = scheme.secondaryContainer,
                        fg = scheme.onSecondaryContainer,
                    )
                    HubStatBox(
                        modifier = Modifier.weight(1f),
                        value = "${wrapped.completionRatePercent}%",
                        label = "Tuntas",
                        bg = scheme.tertiaryContainer,
                        fg = scheme.onTertiaryContainer,
                    )
                }
            }

            // 8. Playlist Wrapped-mu (Current Year + Archive Multi-Tahun)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.spaceLg),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExpressiveSectionHeader(
                        title = "Playlist Wrapped-mu",
                        badge = "${wrapped.topSongs.size} lagu",
                    )
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = scheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = scheme.tertiary,
                                    modifier = Modifier.size(60.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${wrapped.year}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = scheme.onTertiary,
                                        )
                                    }
                                }
                                Text(
                                    text = "Sonora Wrapped ${wrapped.year}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Button(
                                    onClick = { viewModel.playWrappedPlaylist(wrapped) },
                                    modifier = Modifier.weight(1f),
                                    shape = expressiveConnectedShape(index = 0, count = 2),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = scheme.primary,
                                        contentColor = scheme.onPrimary,
                                    ),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Putar", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { viewModel.saveWrappedPlaylist() },
                                    enabled = !uiState.wrappedPlaylistSaved && wrapped.topSongs.isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                    shape = expressiveConnectedShape(index = 1, count = 2),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = scheme.secondaryContainer,
                                        contentColor = scheme.onSecondaryContainer,
                                        disabledContainerColor = scheme.tertiaryContainer,
                                        disabledContentColor = scheme.onTertiaryContainer,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = if (uiState.wrappedPlaylistSaved) {
                                            Icons.AutoMirrored.Rounded.PlaylistAddCheck
                                        } else {
                                            Icons.AutoMirrored.Rounded.PlaylistAdd
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (uiState.wrappedPlaylistSaved) "Tersimpan" else "Simpan",
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.wrappedArchivePlaylists.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExpressiveSectionHeader(
                            title = "Arsip Playlist Wrapped",
                            badge = "${uiState.wrappedArchivePlaylists.size}",
                            modifier = Modifier.padding(horizontal = spacing.spaceLg),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spacing.spaceLg),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(uiState.wrappedArchivePlaylists) { idx, playlist ->
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (idx % 2 == 0) scheme.primaryContainer else scheme.tertiaryContainer,
                                    modifier = Modifier
                                        .width(142.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { viewModel.playArchivePlaylist(playlist) },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(118.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(scheme.surface),
                                        ) {
                                            if (!playlist.coverUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = playlist.coverUrl,
                                                    contentDescription = playlist.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                        }
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (idx % 2 == 0) scheme.onPrimaryContainer else scheme.onTertiaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${playlist.songs.size} lagu",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = (if (idx % 2 == 0) scheme.onPrimaryContainer else scheme.onTertiaryContainer)
                                                .copy(alpha = 0.78f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubStatBox(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = bg,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = fg,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.8f),
            )
        }
    }
}
