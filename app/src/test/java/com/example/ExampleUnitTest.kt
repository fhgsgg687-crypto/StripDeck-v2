package com.example

import com.example.data.ComicRepository
import com.example.model.ComicGenre
import com.example.model.ExploreSortOption
import com.example.model.LibraryShelfStatus
import com.example.model.MoodTag
import com.example.model.WorldComicItem
import com.example.model.WorldSource
import com.example.model.toSavedWorldComic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun catalogAndRandomizersWork() {
        val repo = ComicRepository()
        assertTrue(repo.allSeries.size >= 12)
        assertTrue(repo.allStrips.size >= 25)

        val first = repo.pickRandomStrip()
        val second = repo.pickRandomStrip(excludeId = first.id)
        assertNotEquals(first.id, second.id)

        val sciFiStrip = repo.pickRandomStripByGenre(ComicGenre.SCI_FI)
        assertEquals(ComicGenre.SCI_FI, repo.getSeriesById(sciFiStrip.seriesId)?.genre)

        val moodStrip = repo.pickRandomStripByMood(MoodTag.QUICK_LAUGH)
        assertTrue(MoodTag.QUICK_LAUGH in moodStrip.moodTags)

        val mix = repo.pickRandomMix(3)
        assertEquals(3, mix.size)

        val filteredByTitle = repo.filterSeries("Marmalade", null, ExploreSortOption.POPULAR)
        assertEquals(1, filteredByTitle.size)
        assertEquals("marmalade_toast", filteredByTitle.first().id)

        val filteredByGenreQuery = repo.filterSeries("sci fi", null, ExploreSortOption.POPULAR)
        assertTrue(filteredByGenreQuery.isNotEmpty())
        assertTrue(filteredByGenreQuery.all { it.genre == ComicGenre.SCI_FI })

        val filteredStrips = repo.filterStrips("Gravity Audit", null)
        assertEquals(1, filteredStrips.size)
        assertEquals("mt_001", filteredStrips.first().id)

        val upcoming = repo.getUpcomingStripSchedule()
        assertTrue(upcoming.size >= 5)
        assertTrue(upcoming.all { it.releaseDate.contains("2026") && repo.getSeriesById(it.seriesId) != null })

        val sampleWorld = WorldComicItem(
            id = "ol_test_1",
            source = WorldSource.WORLD_CATALOG,
            title = "Tintin in Tibet",
            creator = "Herge",
            yearOrDate = "1960",
            issueLabel = "Vol. 20",
            genres = listOf("Adventure"),
            synopsis = "Classic European comic.",
            coverUrl = null,
            statsLabel = "4.8",
            externalReadUrl = "https://openlibrary.org/works/OL1W"
        )
        val saved = sampleWorld.toSavedWorldComic(LibraryShelfStatus.READING)
        assertEquals(LibraryShelfStatus.READING, saved.resolveShelfStatus())
        assertEquals("Pull List", LibraryShelfStatus.READING.label)
        assertEquals("Collection", LibraryShelfStatus.COLLECTED.label)
        assertEquals(3, com.example.model.HomeSpotlightTab.entries.size)
        assertEquals(WorldSource.WORLD_CATALOG, saved.resolveSource())
        assertEquals(sampleWorld.title, saved.toWorldComicItem().title)
        assertEquals("Vol. 20", saved.toWorldComicItem().issueLabel)

        val calendar = repo.getChronologicalIssueCalendar()
        assertTrue(calendar.size == repo.allStrips.size + repo.getUpcomingStripSchedule().size)
        assertTrue(calendar.first().isUpcoming)
        assertTrue(calendar.first().sortKey > calendar.last().sortKey)

        assertEquals("Issue #12", repo.extractIssueOrVolumeLabel("Action Comics #12 (1939)"))
        assertEquals("Issue #5", repo.extractIssueOrVolumeLabel("Chacha Chaudhary Issue 5"))
        assertEquals("Vol. 3", repo.extractIssueOrVolumeLabel("Batman Vol. 3: Year One"))
        assertEquals("Issue #42", repo.extractIssueOrVolumeLabel("Classic Archive", explicitIssue = "42"))

        val stripByIssue = repo.filterStrips("#1042", null)
        assertTrue(stripByIssue.any { it.stripNumber == 1042 })
        val stripByDate = repo.filterStrips("Nov 22", null)
        assertTrue(stripByDate.any { it.publishDate.contains("Nov 22") })

        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(com.example.data.FlexibleTextAdapter())
            .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val libAdapter = moshi.adapter(com.example.model.SavedWorldComicLibrary::class.java)
        val json = libAdapter.toJson(com.example.model.SavedWorldComicLibrary(listOf(saved)))
        val decoded = libAdapter.fromJson(json)
        assertEquals(1, decoded?.items?.size)
        assertEquals("Tintin in Tibet", decoded?.items?.first()?.title)
        assertEquals("Vol. 20", decoded?.items?.first()?.issueLabel)
    }

    @Test
    fun comicVineMappingAndKeyValidationWork() {
        val placeholderRepo = ComicRepository(
            comicVineApiKeyProvider = { ComicRepository.COMICVINE_PLACEHOLDER }
        )
        assertEquals(false, placeholderRepo.isComicVineConfigured())

        val blankRepo = ComicRepository(comicVineApiKeyProvider = { "   " })
        assertEquals(false, blankRepo.isComicVineConfigured())

        val activeRepo = ComicRepository(comicVineApiKeyProvider = { "test_real_key_123" })
        assertEquals(true, activeRepo.isComicVineConfigured())

        val issueDto = com.example.data.ComicVineResourceDto(
            id = 987654,
            name = "The Dark Hunt",
            issueNumber = "1",
            storeDate = "2026-11-18",
            coverDate = "2027-01-01",
            description = "<p>A brand new <b>Gotham</b> chapter begins.</p>",
            resourceType = "issue",
            volume = com.example.data.ComicVineNamedRefDto(id = 456, name = "Absolute Batman"),
            publisher = com.example.data.ComicVineNamedRefDto(id = 10, name = "DC Comics"),
            image = com.example.data.ComicVineImageDto(
                mediumUrl = "https://comicvine.gamespot.com/a/uploads/scale_medium/sample.jpg"
            ),
            siteDetailUrl = "https://comicvine.gamespot.com/absolute-batman-1/4000-987654/"
        )

        val mappedIssue = with(activeRepo) { issueDto.toWorldComicItem() }!!
        assertEquals("cv_iss_987654", mappedIssue.id)
        assertEquals(WorldSource.COMICVINE, mappedIssue.source)
        assertEquals("Absolute Batman #1: The Dark Hunt", mappedIssue.title)
        assertEquals("Issue #1", mappedIssue.issueLabel)
        assertEquals("2026-11-18", mappedIssue.yearOrDate)
        assertEquals("DC Comics", mappedIssue.creator)
        assertEquals("A brand new Gotham chapter begins.", mappedIssue.synopsis)

        val volumeDto = com.example.data.ComicVineResourceDto(
            id = 555,
            name = "Ultimate Spider-Man",
            countOfIssues = 24,
            startYear = "2024",
            resourceType = "volume",
            publisher = com.example.data.ComicVineNamedRefDto(id = 31, name = "Marvel")
        )
        val mappedVolume = with(activeRepo) { volumeDto.toWorldComicItem() }!!
        assertEquals("cv_vol_555", mappedVolume.id)
        assertEquals("Ultimate Spider-Man", mappedVolume.title)
        assertEquals("24 Issues", mappedVolume.issueLabel)
        assertEquals("2024", mappedVolume.yearOrDate)
        assertEquals("Marvel", mappedVolume.creator)
    }

    @Test
    fun aiptSolicitationParsingAndSixMonthWindowWork() {
        val decCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 9, 10, 0, 0)
        }
        val window = com.example.data.AiptSolicitationParser.buildUpcomingSixMonthWindow(decCal.timeInMillis)
        assertEquals(6, window.size)
        assertEquals("2026-12", window[0].key)
        assertEquals("Dec 2026", window[0].label)
        assertEquals("2027-01", window[1].key)
        assertEquals("2027-05", window[5].key)
        assertEquals("May 2027", window[5].label)

        assertEquals("Marvel", com.example.data.AiptSolicitationParser.detectPublisher("Full February 2027 Marvel Comics solicitations"))
        assertEquals("DC Comics", com.example.data.AiptSolicitationParser.detectPublisher("Full March 2027 DC Comics solicitations"))
        assertEquals("Image Comics", com.example.data.AiptSolicitationParser.detectPublisher("Image Comics April 2027 Solicitations"))
        assertEquals("Dark Horse", com.example.data.AiptSolicitationParser.detectPublisher("Dark Horse Comics May 2027 Solicits"))
        assertEquals("BOOM! Studios", com.example.data.AiptSolicitationParser.detectPublisher("BOOM! Studios February 2027 Solicitations"))

        val samplePost = com.example.data.AiptPostDto(
            id = 99001L,
            date = "2026-12-01T10:00:00",
            link = "https://aiptcomics.com/2026/12/01/marvel-comics-february-2027-solicitations/",
            title = com.example.data.AiptRenderedTextDto("Full February 2027 Marvel Comics solicitations"),
            content = com.example.data.AiptRenderedTextDto(
                """
                <img src="https://aiptcomics.com/wp-content/uploads/2026/12/spidey1.jpg" />
                <p><strong>AMAZING SPIDER-MAN #65</strong></p>
                <p>Written by Joe Kelly</p>
                <p>Art by Pepe Larraz</p>
                <p>A colossal showdown hits Manhattan on February 17, 2027!</p>
                <p>On Sale: February 17, 2027 | ${'$'}4.99</p>
                <img src="https://aiptcomics.com/wp-content/uploads/2026/12/xmen1.jpg" />
                <p><strong>X-MEN #14</strong></p>
                <p>Written by Jed MacKay</p>
                <p>On Sale: February 24, 2027 | ${'$'}3.99</p>
                """.trimIndent()
            )
        )

        val validKeys = window.map { it.key }.toSet()
        val parsed = com.example.data.AiptSolicitationParser.parsePostToSolicitItems(samplePost, validKeys)
        assertEquals(2, parsed.size)

        val first = parsed[0]
        assertEquals("Marvel", first.publisher)
        assertEquals("2027-02", first.monthKey)
        assertEquals("Feb 2027", first.monthLabel)
        assertEquals("AMAZING SPIDER-MAN #65", first.item.title)
        assertEquals("Issue #65", first.item.issueLabel)
        assertEquals("February 17, 2027", first.item.yearOrDate)
        assertEquals("$4.99", first.priceLabel)
        assertEquals("https://aiptcomics.com/wp-content/uploads/2026/12/spidey1.jpg", first.item.coverUrl)
        assertTrue(first.item.creator.contains("Joe Kelly"))

        val second = parsed[1]
        assertEquals("X-MEN #14", second.item.title)
        assertEquals("Issue #14", second.item.issueLabel)
        assertEquals("$3.99", second.priceLabel)
        assertEquals("https://aiptcomics.com/wp-content/uploads/2026/12/xmen1.jpg", second.item.coverUrl)
    }

    @Test
    fun issueByIssueCharacterCreditsModelWorks() {
        val repo = ComicRepository()
        val series = repo.allSeries.first()
        val firstStrip = series.strips.first()
        val panelArchetypes = firstStrip.panels.flatMap {
            listOfNotNull(it.archetype, it.secondaryArchetype)
        }.toSet()
        val matchedCast = series.characters.filter { it.archetype in panelArchetypes }
            .ifEmpty { series.characters }
        assertTrue(matchedCast.isNotEmpty())

        val credit = com.example.model.ComicCharacterCredit(
            id = "cv_char_1443",
            name = "Amadeus Cho (future)",
            role = "Main hero",
            imageUrl = "https://comicvine.gamespot.com/a/uploads/scale_medium/amadeus.jpg"
        )
        val edition = com.example.model.WorldIssueEdition(
            issueOrEditionTitle = "Issue #1 • Worldbreaker",
            releaseDate = "2022-11-30",
            publisherOrDetail = "Marvel",
            issueId = 955100,
            characters = listOf(credit)
        )
        assertEquals(955100, edition.issueId)
        assertEquals(1, edition.characters.size)
        assertEquals("Amadeus Cho (future)", edition.characters.first().name)
        assertEquals("Main hero", edition.characters.first().role)
        assertTrue(edition.characters.first().imageUrl!!.startsWith("https://"))
    }

    @Test
    fun coverPriceVariantsReadingOrderBackupAndAlertsWork() {
        assertEquals(4.99, com.example.model.parsePriceFromText("On Sale: Feb 17, 2027 | \$4.99"))
        assertEquals(null, com.example.model.parsePriceFromText("No price listed"))

        val samplePost = com.example.data.AiptPostDto(
            id = 88002L,
            date = "2026-12-02T10:00:00",
            link = "https://aiptcomics.com/2026/12/02/dc-comics-february-2027-solicitations/",
            title = com.example.data.AiptRenderedTextDto("Full February 2027 DC Comics solicitations"),
            content = com.example.data.AiptRenderedTextDto(
                """
                <img src="https://aiptcomics.com/wp-content/uploads/2026/12/batman_main.jpg" />
                <img src="https://aiptcomics.com/wp-content/uploads/2026/12/batman_var.jpg" />
                <p><strong>ABSOLUTE BATMAN #15</strong></p>
                <p>Written by Scott Snyder</p>
                <p>Cover A Nick Dragotta | Variant Cover Jim Lee</p>
                <p>On Sale: February 10, 2027 | ${'$'}5.99</p>
                """.trimIndent()
            )
        )
        val validKeys = setOf("2027-02")
        val parsed = com.example.data.AiptSolicitationParser.parsePostToSolicitItems(samplePost, validKeys)
        assertEquals(1, parsed.size)
        val batman = parsed.first().item
        assertEquals(5.99, batman.priceUsd)
        assertEquals(2, batman.variantCovers.size)
        assertEquals("https://aiptcomics.com/wp-content/uploads/2026/12/batman_main.jpg", batman.variantCovers[0].imageUrl)
        assertEquals("https://aiptcomics.com/wp-content/uploads/2026/12/batman_var.jpg", batman.variantCovers[1].imageUrl)

        val repo = ComicRepository()
        val guides = repo.getReadingOrderGuides()
        assertTrue(guides.size >= 5)
        assertTrue(guides.all { it.steps.isNotEmpty() })

        val nowCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 9, 8, 0, 0)
        }.timeInMillis
        val futureTrigger = com.example.notifications.ReleaseAlertHelper.parseReleaseDateTriggerMillis(
            dateText = "2027-02-17",
            nowMillis = nowCal
        )
        assertTrue(futureTrigger != null && futureTrigger > nowCal)

        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val backupAdapter = moshi.adapter(com.example.model.StripDeckBackupPayload::class.java)
        val payload = com.example.model.StripDeckBackupPayload(
            version = 1,
            exportedAtEpochMs = 1796800000000L,
            favoriteSeriesIds = listOf("marmalade_toast"),
            bookmarkedStripIds = listOf("mt_001"),
            readStripIds = listOf("mt_001"),
            savedWorldComics = listOf(batman.toSavedWorldComic(LibraryShelfStatus.READING, alertEnabled = true)),
            alertEnabledIds = listOf(batman.id),
            completedReadingStepIds = listOf(guides.first().steps.first().id),
            globalAlertsEnabled = true,
            priceCurrencyName = com.example.model.PullListCurrency.INR.name
        )
        val json = backupAdapter.toJson(payload)
        val decoded = backupAdapter.fromJson(json)
        assertEquals(1, decoded?.savedWorldComics?.size)
        assertEquals(5.99, decoded?.savedWorldComics?.first()?.resolvedPriceOrDefault())
        assertTrue(decoded?.globalAlertsEnabled == true)
        assertEquals("INR", decoded?.priceCurrencyName)
    }
}


