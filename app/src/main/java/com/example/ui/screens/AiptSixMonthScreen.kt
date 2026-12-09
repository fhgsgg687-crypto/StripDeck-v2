package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AiptPublisherFilter
import com.example.model.AiptSolicitItem
import com.example.model.LibraryShelfStatus
import com.example.model.WorldComicItem
import com.example.ui.AiptSixMonthUiState
import com.example.ui.ComicUiState
import com.example.ui.components.RandomActionPillButton
import com.example.ui.theme.LocalComicColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiptSixMonthScreen(
    uiState: ComicUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectPublisher: (AiptPublisherFilter) -> Unit,
    onSelectMonth: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRollRandomAipt: () -> Unit,
    onToggleSaveWorldComic: (WorldComicItem) -> Unit,
    onSaveWorldComicWithStatus: (WorldComicItem, LibraryShelfStatus) -> Unit,
    onLoadWorldComicIssues: (WorldComicItem) -> Unit,
    onLoadCharactersForIssue: (Int) -> Unit = {},
    onClearWorldComicIssues: () -> Unit,
    onToggleReleaseAlert: (WorldComicItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val comicColors = LocalComicColors.current
    var selectedItem by remember { mutableStateOf<WorldComicItem?>(null) }

    val savedMap = remember(uiState.preferences.savedWorldComics) {
        uiState.preferences.savedWorldComics.associateBy { it.id }
    }

    val monthRangeLabel = remember(uiState.aiptMonthOptions) {
        val first = uiState.aiptMonthOptions.firstOrNull()?.label
        val last = uiState.aiptMonthOptions.lastOrNull()?.label
        if (first != null && last != null) "$first – $last" else "Next 6 Months"
    }

    val allLoadedItems = (uiState.aiptSolicitsState as? AiptSixMonthUiState.Success)?.items.orEmpty()
    val filteredItems = remember(
        allLoadedItems,
        uiState.selectedAiptMonthKey,
        uiState.aiptSearchQuery
    ) {
        val q = uiState.aiptSearchQuery.trim().lowercase().removePrefix("#")
        allLoadedItems.filter { solicit ->
            val matchesMonth = uiState.selectedAiptMonthKey == null ||
                solicit.monthKey == uiState.selectedAiptMonthKey
            val matchesQuery = q.isEmpty() ||
                solicit.item.title.lowercase().contains(q) ||
                solicit.publisher.lowercase().contains(q) ||
                solicit.item.creator.lowercase().contains(q) ||
                solicit.monthLabel.lowercase().contains(q) ||
                solicit.item.yearOrDate.lowercase().contains(q) ||
                (solicit.item.issueLabel?.lowercase()?.contains(q) == true)
            matchesMonth && matchesQuery
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("aipt_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = "Next 6 Months • AIPT Radar",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Marvel, DC & World Publishers ($monthRangeLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = comicColors.sundayYellow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("aipt_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh AIPT 6-Month Solicitations"
                    )
                }
            }

            // Search + Random 6M Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.aiptSearchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search Marvel, DC, #issue, creator...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.aiptSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("aipt_search_clear_btn")
                            ) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("aipt_search_input")
                )
                RandomActionPillButton(
                    label = "Random 6M",
                    onClick = onRollRandomAipt,
                    icon = Icons.Filled.Casino,
                    containerColor = comicColors.sundayYellow,
                    contentColor = comicColors.onSundayYellow,
                    testTag = "aipt_random_btn"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 6-Month Window Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.selectedAiptMonthKey == null,
                        onClick = { onSelectMonth(null) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("All 6 Months") },
                        modifier = Modifier.testTag("aipt_month_all")
                    )
                }
                items(uiState.aiptMonthOptions, key = { it.key }) { option ->
                    FilterChip(
                        selected = uiState.selectedAiptMonthKey == option.key,
                        onClick = {
                            onSelectMonth(
                                if (uiState.selectedAiptMonthKey == option.key) null else option.key
                            )
                        },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("aipt_month_${option.key}")
                    )
                }
            }

            // Publisher Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AiptPublisherFilter.entries, key = { it.name }) { pub ->
                    FilterChip(
                        selected = uiState.selectedAiptPublisher == pub,
                        onClick = { onSelectPublisher(pub) },
                        leadingIcon = if (pub == AiptPublisherFilter.WORLD_INDIE) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(pub.label) },
                        modifier = Modifier.testTag("aipt_pub_${pub.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (val state = uiState.aiptSolicitsState) {
                is AiptSixMonthUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Fetching 6-month Marvel, DC & World solicitations from AIPT Comics...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is AiptSixMonthUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Could not load AIPT 6-month solicitations",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("aipt_retry_btn")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry AIPT Sync")
                                }
                            }
                        }
                    }
                }

                is AiptSixMonthUiState.Success -> {
                    if (filteredItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No solicitations matched this month or filter",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Try switching to All 6 Months or All Publishers, or refresh from AIPT Comics.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                onSelectMonth(null)
                                                onSearchQueryChange("")
                                                onSelectPublisher(AiptPublisherFilter.ALL)
                                            }
                                        ) {
                                            Text("Reset Filters")
                                        }
                                        Button(onClick = onRefresh) {
                                            Text("Refresh")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            uiState.aiptRandomSpotlight?.let { spotlight ->
                                item(key = "aipt_random_spotlight") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = comicColors.sundayYellow.copy(alpha = 0.14f),
                                        border = BorderStroke(1.5.dp, comicColors.sundayYellow),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { selectedItem = spotlight.item }
                                            .testTag("aipt_random_spotlight_card")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            WorldCoverBox(
                                                coverUrl = spotlight.item.coverUrl,
                                                title = spotlight.item.title,
                                                width = 56.dp,
                                                height = 80.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "RANDOM 6M PICK • ${spotlight.publisher.uppercase()} • ${spotlight.monthLabel}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = comicColors.sundayYellow,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = spotlight.item.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Release: ${spotlight.item.yearOrDate} • ${spotlight.item.issueLabel ?: "Issue"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { onToggleSaveWorldComic(spotlight.item) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = if (spotlight.item.id in savedMap) {
                                                        Icons.Filled.Bookmark
                                                    } else {
                                                        Icons.Filled.BookmarkBorder
                                                    },
                                                    contentDescription = "Save Random Pick",
                                                    tint = comicColors.sundayYellow
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "aipt_count_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${filteredItems.size} Upcoming Releases",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Source: AIPT Comics • Track Only",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(filteredItems, key = { it.item.id }) { solicit ->
                                AiptSolicitCard(
                                    solicit = solicit,
                                    savedStatus = savedMap[solicit.item.id]?.resolveShelfStatus(),
                                    onToggleSave = { onToggleSaveWorldComic(solicit.item) },
                                    onClick = { selectedItem = solicit.item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        LaunchedEffect(item.id) {
            onLoadWorldComicIssues(item)
        }
        WorldComicCollectorSheet(
            item = item,
            savedStatus = savedMap[item.id]?.resolveShelfStatus(),
            historyState = uiState.worldIssueHistoryState,
            issueCharactersMap = uiState.issueCharactersMap,
            loadingIssueCharacterIds = uiState.loadingIssueCharacterIds,
            issueVariantsMap = uiState.issueVariantsMap,
            issueStoryArcsMap = uiState.issueStoryArcsMap,
            isReleaseAlertEnabled = item.id in uiState.preferences.alertEnabledIds,
            priceCurrency = uiState.preferences.priceCurrency,
            onToggleReleaseAlert = { onToggleReleaseAlert(item) },
            onLoadCharactersForIssue = onLoadCharactersForIssue,
            onSaveWithStatus = { status -> onSaveWorldComicWithStatus(item, status) },
            onToggleSave = { onToggleSaveWorldComic(item) },
            onRollRandom = {
                val picked = allLoadedItems.filter { it.item.id != item.id }.ifEmpty { allLoadedItems }
                val next = picked.randomOrNull()?.item
                selectedItem = next
                if (next == null) {
                    onClearWorldComicIssues()
                }
            },
            onDismiss = {
                selectedItem = null
                onClearWorldComicIssues()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiptSolicitCard(
    solicit: AiptSolicitItem,
    savedStatus: LibraryShelfStatus?,
    onToggleSave: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val comicColors = LocalComicColors.current
    val pubColor = publisherBadgeColor(solicit.publisher)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, comicColors.inkBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("aipt_item_${solicit.item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorldCoverBox(
                coverUrl = solicit.item.coverUrl,
                title = solicit.item.title,
                width = 72.dp,
                height = 104.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = pubColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = solicit.publisher,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = pubColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = solicit.monthLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    solicit.item.issueLabel?.let { issue ->
                        Surface(
                            color = comicColors.mint.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = issue,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = comicColors.mint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    solicit.priceLabel?.let { price ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = price,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (savedStatus != null) {
                        Surface(
                            color = comicColors.sundayYellow,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = savedStatus.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = comicColors.onSundayYellow,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = solicit.item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = solicit.item.creator,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = comicColors.sundayYellow,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "On Sale: ${solicit.item.yearOrDate}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = comicColors.sundayYellow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = solicit.item.synopsis,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("aipt_save_btn_${solicit.item.id}")
            ) {
                Icon(
                    imageVector = if (savedStatus != null) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (savedStatus != null) "Remove from Collection" else "Add to Pull List",
                    tint = if (savedStatus != null) comicColors.sundayYellow else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun publisherBadgeColor(publisher: String): Color {
    return when (publisher) {
        "Marvel" -> Color(0xFFEF4444)
        "DC Comics" -> Color(0xFF3B82F6)
        "Image Comics", "Ghost Machine" -> Color(0xFF38BDF8)
        "Dark Horse" -> Color(0xFFF59E0B)
        "IDW" -> Color(0xFF10B981)
        "BOOM! Studios" -> Color(0xFFA855F7)
        "Dynamite" -> Color(0xFFF97316)
        "Oni Press" -> Color(0xFFEC4899)
        else -> Color(0xFF2DD4BF)
    }
}
