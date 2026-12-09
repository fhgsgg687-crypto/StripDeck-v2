package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LibraryShelfStatus
import com.example.model.PullListCurrency
import com.example.model.SavedWorldComic
import com.example.model.WorldComicItem
import com.example.ui.ComicUiState
import com.example.ui.components.ComicSeriesCard
import com.example.ui.components.RandomActionPillButton
import com.example.ui.components.StripListPreviewCard
import com.example.ui.theme.LocalComicColors
import java.util.Locale
import kotlinx.coroutines.launch

private const val USD_TO_INR = 85.0
private val pricePresetOptions = listOf(2.99, 3.99, 4.99, 5.99, 7.99, 9.99, 14.99)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavedScreen(
    uiState: ComicUiState,
    onOpenSeries: (String) -> Unit,
    onOpenStrip: (String) -> Unit,
    onToggleFavoriteSeries: (String) -> Unit,
    onToggleBookmarkStrip: (String) -> Unit,
    onUpdateWorldComicStatus: (String, LibraryShelfStatus) -> Unit,
    onRemoveWorldComic: (String) -> Unit,
    onOpenWorldHub: () -> Unit,
    onRandomFromSaved: () -> Unit,
    onDiscoverRandomAny: () -> Unit,
    onTogglePriceCurrency: () -> Unit = {},
    onUpdateWorldComicPrice: (String, Double?) -> Unit = { _, _ -> },
    onToggleComicAlert: (WorldComicItem) -> Unit = {},
    onSetGlobalAlerts: (Boolean) -> Unit = {},
    onSendDigestAlert: () -> Unit = {},
    onExportBackupJson: suspend () -> String = { "{}" },
    onImportBackupJson: (String) -> Unit = {},
    onClearStatusBanner: () -> Unit = {},
    onShowStatusBanner: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val comicColors = LocalComicColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var libraryQuery by remember { mutableStateOf("") }
    var selectedShelf by remember { mutableStateOf<LibraryShelfStatus?>(null) }
    var editingPriceEntry by remember { mutableStateOf<SavedWorldComic?>(null) }
    var pendingAlertComic by remember { mutableStateOf<WorldComicItem?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingAlertComic
        pendingAlertComic = null
        if (granted) {
            if (pending != null) {
                onToggleComicAlert(pending)
            } else {
                onSetGlobalAlerts(true)
            }
        } else {
            onShowStatusBanner("Notification permission denied. Enable notifications in Settings to receive release reminders.")
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output file")
                }.onSuccess {
                    onShowStatusBanner("Collection backup exported to JSON file!")
                }.onFailure { err ->
                    onShowStatusBanner("Export failed: ${err.localizedMessage ?: "Storage error"}")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to read backup file")
                }.onSuccess { text ->
                    onImportBackupJson(text)
                }.onFailure { err ->
                    onShowStatusBanner("Import failed: ${err.localizedMessage ?: "Invalid file"}")
                }
            }
        }
    }

    val favSeriesAll = uiState.allSeries.filter { it.id in uiState.preferences.favoriteSeriesIds }
    val bookmarkedStripsAll = uiState.allSeries
        .flatMap { it.strips }
        .filter { it.id in uiState.preferences.bookmarkedStripIds }
    val savedWorldAll = uiState.preferences.savedWorldComics
    val currency = uiState.preferences.priceCurrency

    val pullListItems = remember(savedWorldAll) {
        savedWorldAll.filter { it.resolveShelfStatus() == LibraryShelfStatus.READING }
    }
    val wishlistItems = remember(savedWorldAll) {
        savedWorldAll.filter { it.resolveShelfStatus() == LibraryShelfStatus.WANT_TO_READ }
    }
    val pullListUsdTotal = remember(pullListItems) { pullListItems.sumOf { it.resolvedPriceOrDefault() } }
    val wishlistUsdTotal = remember(wishlistItems) { wishlistItems.sumOf { it.resolvedPriceOrDefault() } }
    val allTrackedUsdTotal = remember(savedWorldAll) { savedWorldAll.sumOf { it.resolvedPriceOrDefault() } }

    val q = libraryQuery.trim().lowercase()
    val cleanQ = q.removePrefix("#")
    val filteredWorld = savedWorldAll.filter { entry ->
        val matchesShelf = selectedShelf == null || entry.resolveShelfStatus() == selectedShelf
        val matchesQuery = q.isEmpty() ||
            entry.title.lowercase().contains(q) ||
            entry.creator.lowercase().contains(q) ||
            entry.yearOrDate.lowercase().contains(q) ||
            (entry.issueLabel?.lowercase()?.contains(q) == true) ||
            entry.genres.any { it.lowercase().contains(q) }
        matchesShelf && matchesQuery
    }
    val filteredFavSeries = if (q.isEmpty() && selectedShelf == null) {
        favSeriesAll
    } else if (selectedShelf != null) {
        emptyList()
    } else {
        favSeriesAll.filter {
            it.title.lowercase().contains(q) || it.creator.lowercase().contains(q)
        }
    }
    val filteredBookmarkedStrips = if (q.isEmpty() && selectedShelf == null) {
        bookmarkedStripsAll
    } else if (selectedShelf != null) {
        emptyList()
    } else {
        bookmarkedStripsAll.filter {
            it.title.lowercase().contains(q) ||
                it.publishDate.lowercase().contains(q) ||
                it.stripNumber.toString().contains(cleanQ)
        }
    }

    val totalSavedCount = savedWorldAll.size + favSeriesAll.size + bookmarkedStripsAll.size

    fun requestNotificationAndRun(comic: WorldComicItem?, action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingAlertComic = comic
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pull List & Collection",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "$totalSavedCount tracked items • Collection, Pull List & Series",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (favSeriesAll.isNotEmpty() || bookmarkedStripsAll.isNotEmpty()) {
                        RandomActionPillButton(
                            label = "Random Saved",
                            onClick = onRandomFromSaved,
                            icon = Icons.Filled.Casino,
                            testTag = "saved_random_btn"
                        )
                    }
                }
            }

            // Dismissible Status Banner
            uiState.statusBannerMessage?.let { message ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = comicColors.sundayYellow.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, comicColors.sundayYellow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearStatusBanner,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss message"
                                )
                            }
                        }
                    }
                }
            }

            // Stats Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadgeCard(
                        value = "${savedWorldAll.size}",
                        label = "World Box",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadgeCard(
                        value = "${pullListItems.size}",
                        label = "Pull List",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadgeCard(
                        value = "${favSeriesAll.size}",
                        label = "Fav Series",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadgeCard(
                        value = "${bookmarkedStripsAll.size}",
                        label = "Issues",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Pull List Budget & Cost Calculator Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, comicColors.inkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pull_list_budget_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AttachMoney,
                                    contentDescription = null,
                                    tint = comicColors.mint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Pull List Cost Calculator",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "Tap any comic's price tag below to adjust cover price",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FilterChip(
                                selected = currency == PullListCurrency.INR,
                                onClick = onTogglePriceCurrency,
                                label = { Text(currency.label) },
                                modifier = Modifier.testTag("budget_currency_toggle")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BudgetMetricPill(
                                title = "Pull List (${pullListItems.size})",
                                amount = formatPrice(pullListUsdTotal, currency),
                                highlight = true,
                                modifier = Modifier.weight(1f)
                            )
                            BudgetMetricPill(
                                title = "Wishlist (${wishlistItems.size})",
                                amount = formatPrice(wishlistUsdTotal, currency),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                            BudgetMetricPill(
                                title = "Total Box (${savedWorldAll.size})",
                                amount = formatPrice(allTrackedUsdTotal, currency),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Release Day Notifications Card
            item {
                val activeAlertCount = uiState.preferences.alertEnabledIds.size
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, comicColors.inkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("release_alerts_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (uiState.preferences.globalAlertsEnabled) {
                                        Icons.Filled.NotificationsActive
                                    } else {
                                        Icons.Filled.NotificationsNone
                                    },
                                    contentDescription = null,
                                    tint = comicColors.sundayYellow
                                )
                                Column {
                                    Text(
                                        text = "Release Day Notifications",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$activeAlertCount issue alert${if (activeAlertCount == 1) "" else "s"} armed • Tap bell on any comic",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.preferences.globalAlertsEnabled,
                                onCheckedChange = { wantEnabled ->
                                    if (wantEnabled) {
                                        requestNotificationAndRun(null) {
                                            onSetGlobalAlerts(true)
                                        }
                                    } else {
                                        onSetGlobalAlerts(false)
                                    }
                                },
                                modifier = Modifier.testTag("global_alerts_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                requestNotificationAndRun(null) {
                                    onSendDigestAlert()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("send_digest_alert_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Pull List Release Digest Now")
                        }
                    }
                }
            }

            // Portable Collection Backup & Share Sync Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, comicColors.inkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collection_backup_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Portable Backup & Sync",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Cloud auto-sync is offline because Firebase setup was declined. Export a portable .json backup (save to Drive or Files) or restore anytime.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    exportBackupLauncher.launch("StripDeck_Backup.json")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("export_backup_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export JSON", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("import_backup_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import JSON", maxLines = 1, softWrap = false)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val targetItems = pullListItems.ifEmpty { savedWorldAll }
                                val summaryBody = buildString {
                                    appendLine("StripDeck Pull List (${targetItems.size} comics)")
                                    appendLine("Estimated Total: ${formatPrice(targetItems.sumOf { it.resolvedPriceOrDefault() }, currency)}")
                                    appendLine()
                                    if (targetItems.isEmpty()) {
                                        appendLine("No comics saved yet.")
                                    } else {
                                        targetItems.take(25).forEachIndexed { idx, entry ->
                                            appendLine("${idx + 1}. ${entry.title} • ${entry.yearOrDate} • ${formatPrice(entry.resolvedPriceOrDefault(), currency)}")
                                        }
                                    }
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "My StripDeck Comic Pull List")
                                    putExtra(Intent.EXTRA_TEXT, summaryBody)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Pull List"))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("share_pull_list_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Pull List Summary")
                        }
                    }
                }
            }

            if (totalSavedCount > 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = libraryQuery,
                            onValueChange = { libraryQuery = it },
                            placeholder = { Text("Filter collection by title, #issue, or date...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (libraryQuery.isNotEmpty()) {
                                    IconButton(onClick = { libraryQuery = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear filter")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("library_search_input")
                        )

                        if (savedWorldAll.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedShelf == null,
                                        onClick = { selectedShelf = null },
                                        label = { Text("All (${savedWorldAll.size})") },
                                        modifier = Modifier.testTag("shelf_filter_all")
                                    )
                                }
                                items(LibraryShelfStatus.entries) { status ->
                                    val count = savedWorldAll.count { it.resolveShelfStatus() == status }
                                    FilterChip(
                                        selected = selectedShelf == status,
                                        onClick = {
                                            selectedShelf = if (selectedShelf == status) null else status
                                        },
                                        label = { Text("${status.label} ($count)") },
                                        modifier = Modifier.testTag("shelf_filter_${status.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (totalSavedCount == 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, comicColors.inkBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmarks,
                                contentDescription = null,
                                tint = comicColors.sundayYellow,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.empty_saved_title),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.empty_saved_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onOpenWorldHub,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("empty_library_world_btn")
                            ) {
                                Icon(Icons.Filled.Public, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Explore World Comics")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            RandomActionPillButton(
                                label = "Roll Random Issue",
                                onClick = onDiscoverRandomAny,
                                testTag = "empty_saved_random_btn"
                            )
                        }
                    }
                }
            } else {
                if (filteredWorld.isNotEmpty()) {
                    item {
                        Text(
                            text = "World Collection & Pull List (${filteredWorld.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    items(filteredWorld, key = { "lib_world_${it.id}" }) { savedItem ->
                        val isAlertArmed = (savedItem.id in uiState.preferences.alertEnabledIds) || savedItem.alertEnabled
                        SavedWorldLibraryCard(
                            entry = savedItem,
                            currency = currency,
                            isAlertArmed = isAlertArmed,
                            onChangeStatus = { newStatus ->
                                onUpdateWorldComicStatus(savedItem.id, newStatus)
                            },
                            onToggleAlert = {
                                val worldItem = savedItem.toWorldComicItem()
                                requestNotificationAndRun(worldItem) {
                                    onToggleComicAlert(worldItem)
                                }
                            },
                            onEditPrice = { editingPriceEntry = savedItem },
                            onRemove = { onRemoveWorldComic(savedItem.id) }
                        )
                    }
                }

                if (filteredFavSeries.isNotEmpty()) {
                    item {
                        Text(
                            text = "Tracked Series (${filteredFavSeries.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    items(filteredFavSeries, key = { "fav_${it.id}" }) { series ->
                        ComicSeriesCard(
                            series = series,
                            isFavorite = true,
                            onClick = { onOpenSeries(series.id) },
                            onToggleFavorite = { onToggleFavoriteSeries(series.id) }
                        )
                    }
                }

                if (filteredBookmarkedStrips.isNotEmpty()) {
                    item {
                        Text(
                            text = "Tracked Issues (${filteredBookmarkedStrips.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    items(filteredBookmarkedStrips, key = { "bm_${it.id}" }) { strip ->
                        val series = uiState.allSeries.find { it.id == strip.seriesId }
                        StripListPreviewCard(
                            strip = strip,
                            series = series,
                            isBookmarked = true,
                            onReadClick = { onOpenStrip(strip.id) },
                            onToggleBookmark = { onToggleBookmarkStrip(strip.id) }
                        )
                    }
                }

                if (filteredWorld.isEmpty() && filteredFavSeries.isEmpty() && filteredBookmarkedStrips.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No collection entries match your filter", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = {
                                    libraryQuery = ""
                                    selectedShelf = null
                                }) {
                                    Text("Show All Saved")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    editingPriceEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { editingPriceEntry = null },
            title = {
                Text(
                    text = "Set Cover Price",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pricePresetOptions.forEach { presetUsd ->
                            FilterChip(
                                selected = entry.resolvedPriceOrDefault() == presetUsd,
                                onClick = {
                                    onUpdateWorldComicPrice(entry.id, presetUsd)
                                    editingPriceEntry = null
                                },
                                label = { Text(formatPrice(presetUsd, currency)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateWorldComicPrice(entry.id, null)
                        editingPriceEntry = null
                    }
                ) {
                    Text("Reset Auto")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPriceEntry = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun BudgetMetricPill(
    title: String,
    amount: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val comicColors = LocalComicColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) {
            comicColors.sundayYellow.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = if (highlight) BorderStroke(1.dp, comicColors.sundayYellow) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (highlight) comicColors.sundayYellow else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedWorldLibraryCard(
    entry: SavedWorldComic,
    currency: PullListCurrency,
    isAlertArmed: Boolean,
    onChangeStatus: (LibraryShelfStatus) -> Unit,
    onToggleAlert: () -> Unit,
    onEditPrice: () -> Unit,
    onRemove: () -> Unit
) {
    val comicColors = LocalComicColors.current
    val source = entry.resolveSource()
    val currentStatus = entry.resolveShelfStatus()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, comicColors.inkBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_world_card_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                if (entry.coverUrl != null) {
                    AsyncImage(
                        model = entry.coverUrl,
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(68.dp)
                            .height(94.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .height(94.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = entry.title,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = source.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        entry.issueLabel?.let { issue ->
                            Surface(
                                color = comicColors.sundayYellow,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = issue,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = comicColors.onSundayYellow,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            color = comicColors.mint.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onEditPrice)
                                .testTag("edit_price_chip_${entry.id}")
                        ) {
                            Text(
                                text = formatPrice(entry.resolvedPriceOrDefault(), currency),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = comicColors.mint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.creator,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Release: ${entry.yearOrDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    IconButton(
                        onClick = onToggleAlert,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("saved_alert_btn_${entry.id}")
                    ) {
                        Icon(
                            imageVector = if (isAlertArmed) {
                                Icons.Filled.NotificationsActive
                            } else {
                                Icons.Filled.NotificationsNone
                            },
                            contentDescription = if (isAlertArmed) "Disable Release Alert" else "Enable Release Alert",
                            tint = if (isAlertArmed) comicColors.sundayYellow else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove from Collection",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LibraryShelfStatus.entries) { status ->
                    val selected = status == currentStatus
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) comicColors.sundayYellow else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onChangeStatus(status) }
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) comicColors.onSundayYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val comicColors = LocalComicColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, comicColors.inkBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = comicColors.sundayYellow
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatPrice(usd: Double, currency: PullListCurrency): String {
    return when (currency) {
        PullListCurrency.USD -> "$" + String.format(Locale.US, "%.2f", usd)
        PullListCurrency.INR -> "₹" + String.format(Locale.US, "%.0f", usd * USD_TO_INR)
    }
}
