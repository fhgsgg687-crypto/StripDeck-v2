package com.example.data

import com.example.model.ComicReadingOrderGuide
import com.example.model.ReadingOrderStep

object ReadingOrderCatalog {
    val guides: List<ComicReadingOrderGuide> = listOf(
        ComicReadingOrderGuide(
            id = "ro_one_world_under_doom",
            title = "One World Under Doom (2025–2026)",
            publisher = "Marvel",
            eraLabel = "Modern Event • 6 Parts",
            accentHex = 0xFFEF4444,
            summary = "Sorcerer Supreme Doctor Doom reshapes global Marvel continuity across Avengers, Fantastic Four & X-Men.",
            steps = listOf(
                ReadingOrderStep(
                    id = "doom_1",
                    orderNumber = 1,
                    issueTitle = "Blood Hunt #5 (Epilogue)",
                    releaseYearOrDate = "Jul 2024",
                    roleLabel = "Prelude",
                    summary = "Doctor Strange yields the Sorcerer Supreme mantle to Victor Von Doom.",
                    publisher = "Marvel",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "doom_2",
                    orderNumber = 2,
                    issueTitle = "One World Under Doom #1",
                    releaseYearOrDate = "Feb 2025",
                    roleLabel = "Core #1",
                    summary = "Doom declares himself Emperor of Earth with every world government backing him.",
                    publisher = "Marvel",
                    priceUsd = 5.99
                ),
                ReadingOrderStep(
                    id = "doom_3",
                    orderNumber = 3,
                    issueTitle = "Fantastic Four #29",
                    releaseYearOrDate = "Feb 2025",
                    roleLabel = "Essential Tie-In",
                    summary = "Reed Richards uncovers the magical & diplomatic trap shielding Latveria.",
                    publisher = "Marvel",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "doom_4",
                    orderNumber = 4,
                    issueTitle = "One World Under Doom #3",
                    releaseYearOrDate = "Apr 2025",
                    roleLabel = "Core #3",
                    summary = "The Avengers and Masters of Evil clash over Doom's arcane citadels.",
                    publisher = "Marvel",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "doom_5",
                    orderNumber = 5,
                    issueTitle = "Thunderbolts: Doomstrike #1",
                    releaseYearOrDate = "Mar 2025",
                    roleLabel = "Tie-In",
                    summary = "Bucky Barnes leads a covert team behind Doom's iron borders.",
                    publisher = "Marvel",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "doom_6",
                    orderNumber = 6,
                    issueTitle = "One World Under Doom #9 (Finale)",
                    releaseYearOrDate = "2026",
                    roleLabel = "Finale",
                    summary = "The final reckoning for the Sorcerer Supreme crown.",
                    publisher = "Marvel",
                    priceUsd = 5.99
                )
            )
        ),
        ComicReadingOrderGuide(
            id = "ro_dc_absolute",
            title = "DC All In & Absolute Universe",
            publisher = "DC Comics",
            eraLabel = "2024–2027 Reading Order • 5 Parts",
            accentHex = 0xFF3B82F6,
            summary = "Darkseid's omega energy splits reality into the gritty Absolute DC line alongside the main Justice League Unlimited.",
            steps = listOf(
                ReadingOrderStep(
                    id = "dc_abs_1",
                    orderNumber = 1,
                    issueTitle = "DC All In Special #1",
                    releaseYearOrDate = "Oct 2024",
                    roleLabel = "Start Here",
                    summary = "Double-sided flip issue launching Justice League Unlimited and the Alpha/Absolute Earth.",
                    publisher = "DC Comics",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "dc_abs_2",
                    orderNumber = 2,
                    issueTitle = "Absolute Batman #1",
                    releaseYearOrDate = "Oct 2024",
                    roleLabel = "Core Pillar",
                    summary = "No mansion, no billions — Bruce Wayne as a relentless working-class engineer in Gotham.",
                    publisher = "DC Comics",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "dc_abs_3",
                    orderNumber = 3,
                    issueTitle = "Absolute Wonder Woman #1",
                    releaseYearOrDate = "Oct 2024",
                    roleLabel = "Core Pillar",
                    summary = "Diana raised in the depths of Hades with Circe's forbidden magic.",
                    publisher = "DC Comics",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "dc_abs_4",
                    orderNumber = 4,
                    issueTitle = "Absolute Superman #1",
                    releaseYearOrDate = "Nov 2024",
                    roleLabel = "Core Pillar",
                    summary = "Kal-El lands as an older Kryptonian exile wandering Earth's working zones.",
                    publisher = "DC Comics",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "dc_abs_5",
                    orderNumber = 5,
                    issueTitle = "Justice League Unlimited #1",
                    releaseYearOrDate = "Nov 2024",
                    roleLabel = "Main Universe",
                    summary = "Watchtower opens its doors to every DC hero reacting to the Darkseid anomaly.",
                    publisher = "DC Comics",
                    priceUsd = 3.99
                )
            )
        ),
        ComicReadingOrderGuide(
            id = "ro_secret_wars_2015",
            title = "Jonathan Hickman's Secret Wars (2015)",
            publisher = "Marvel",
            eraLabel = "Classic Saga • 6 Parts",
            accentHex = 0xFFF59E0B,
            summary = "The complete multiverse incursion saga leading to Battleworld and the rebirth of the Marvel Universe.",
            steps = listOf(
                ReadingOrderStep(
                    id = "sw_1",
                    orderNumber = 1,
                    issueTitle = "New Avengers (2013) #1",
                    releaseYearOrDate = "Jan 2013",
                    roleLabel = "Act I",
                    summary = "Black Panther discovers two Earths colliding in Wakanda — the first Incursion.",
                    publisher = "Marvel",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "sw_2",
                    orderNumber = 2,
                    issueTitle = "Avengers (2012) #35 (Time Runs Out)",
                    releaseYearOrDate = "Sep 2014",
                    roleLabel = "Act II",
                    summary = "Eight months later, Steve Rogers hunts the Illuminati as the multiverse shrinks.",
                    publisher = "Marvel",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "sw_3",
                    orderNumber = 3,
                    issueTitle = "Secret Wars (2015) #1",
                    releaseYearOrDate = "May 2015",
                    roleLabel = "Event #1",
                    summary = "Earth-616 collides with Earth-1610 in the final cataclysmic incursion.",
                    publisher = "Marvel",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "sw_4",
                    orderNumber = 4,
                    issueTitle = "Secret Wars #2–#5",
                    releaseYearOrDate = "2015",
                    roleLabel = "Battleworld",
                    summary = "God Emperor Doom rules Battleworld until the life raft survivors awaken.",
                    publisher = "Marvel",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "sw_5",
                    orderNumber = 5,
                    issueTitle = "Secret Wars #9 (Finale)",
                    releaseYearOrDate = "Jan 2016",
                    roleLabel = "Finale",
                    summary = "Reed Richards vs. Doom decides the fate of all reality.",
                    publisher = "Marvel",
                    priceUsd = 5.99
                )
            )
        ),
        ComicReadingOrderGuide(
            id = "ro_energon_universe",
            title = "Skybound Energon Universe",
            publisher = "Image & Indie",
            eraLabel = "2023–2026 Order • 5 Parts",
            accentHex = 0xFF38BDF8,
            summary = "Robert Kirkman, Daniel Warren Johnson & Joshua Williamson unite Void Rivals, Transformers, and G.I. Joe.",
            steps = listOf(
                ReadingOrderStep(
                    id = "en_1",
                    orderNumber = 1,
                    issueTitle = "Void Rivals #1",
                    releaseYearOrDate = "Jun 2023",
                    roleLabel = "Start Here",
                    summary = "Two stranded alien pilots crash-land near a dormant Jetfire.",
                    publisher = "Image Comics",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "en_2",
                    orderNumber = 2,
                    issueTitle = "Transformers #1 (DWJ)",
                    releaseYearOrDate = "Oct 2023",
                    roleLabel = "Core Pillar",
                    summary = "Optimus Prime and the Decepticons awaken on Earth inside the Ark.",
                    publisher = "Image Comics",
                    priceUsd = 4.99
                ),
                ReadingOrderStep(
                    id = "en_3",
                    orderNumber = 3,
                    issueTitle = "Duke #1",
                    releaseYearOrDate = "Dec 2023",
                    roleLabel = "Origin",
                    summary = "Conrad Hauser investigates the giant robot that destroyed Starscream.",
                    publisher = "Image Comics",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "en_4",
                    orderNumber = 4,
                    issueTitle = "Cobra Commander #1",
                    releaseYearOrDate = "Jan 2024",
                    roleLabel = "Villain Rise",
                    summary = "Cobra-La unleashes its ruthless strategist on Earth's Energon reserves.",
                    publisher = "Image Comics",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "en_5",
                    orderNumber = 5,
                    issueTitle = "G.I. Joe #1",
                    releaseYearOrDate = "Nov 2024",
                    roleLabel = "Team Launch",
                    summary = "G.I. Joe and Cobra go to war over Cybertronian technology.",
                    publisher = "Image Comics",
                    priceUsd = 4.99
                )
            )
        ),
        ComicReadingOrderGuide(
            id = "ro_blackest_night",
            title = "DC Blackest Night / Lantern War",
            publisher = "DC Comics",
            eraLabel = "Modern Classic • 4 Parts",
            accentHex = 0xFF10B981,
            summary = "Geoff Johns' cosmic epic uniting all seven emotional spectrum corps against Nekron's Black Lanterns.",
            steps = listOf(
                ReadingOrderStep(
                    id = "bn_1",
                    orderNumber = 1,
                    issueTitle = "Sinestro Corps War (GL #21–25)",
                    releaseYearOrDate = "2007",
                    roleLabel = "Prelude",
                    summary = "The Guardians rewrite the Book of Oa and foresee the Blackest Night prophecy.",
                    publisher = "DC Comics",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "bn_2",
                    orderNumber = 2,
                    issueTitle = "Blackest Night #0–#2",
                    releaseYearOrDate = "2009",
                    roleLabel = "Outbreak",
                    summary = "Black power rings reanimate fallen heroes across Sector 2814.",
                    publisher = "DC Comics",
                    priceUsd = 3.99
                ),
                ReadingOrderStep(
                    id = "bn_3",
                    orderNumber = 3,
                    issueTitle = "Green Lantern #45–48",
                    releaseYearOrDate = "2009",
                    roleLabel = "Corps Alliance",
                    summary = "Hal Jordan teams with Sinestro, Carol Ferris, and Atrocitus.",
                    publisher = "DC Comics",
                    priceUsd = 2.99
                ),
                ReadingOrderStep(
                    id = "bn_4",
                    orderNumber = 4,
                    issueTitle = "Blackest Night #8",
                    releaseYearOrDate = "2010",
                    roleLabel = "Finale",
                    summary = "The White Lantern Entity ignites Brightest Day.",
                    publisher = "DC Comics",
                    priceUsd = 4.99
                )
            )
        ),
        ComicReadingOrderGuide(
            id = "ro_manga_solo_leveling",
            title = "Solo Leveling -> Ragnarok Order",
            publisher = "Manga / Global",
            eraLabel = "Manhwa Saga • 4 Parts",
            accentHex = 0xFFA855F7,
            summary = "Complete chronological reading path from Sung Jinwoo's E-Rank awakening through his son Suho's sequel.",
            steps = listOf(
                ReadingOrderStep(
                    id = "sl_1",
                    orderNumber = 1,
                    issueTitle = "Solo Leveling Ch. 1–45 (Double Dungeon & Job Change)",
                    releaseYearOrDate = "2018",
                    roleLabel = "Arc 1",
                    summary = "Jinwoo receives the System and commands Igris for the first time.",
                    publisher = "Manga / Global",
                    priceUsd = 9.99
                ),
                ReadingOrderStep(
                    id = "sl_2",
                    orderNumber = 2,
                    issueTitle = "Solo Leveling Ch. 90–110 (Jeju Island)",
                    releaseYearOrDate = "2019",
                    roleLabel = "Arc 2",
                    summary = "S-Rank hunters raid Jeju Island and Jinwoo raises Beru.",
                    publisher = "Manga / Global",
                    priceUsd = 9.99
                ),
                ReadingOrderStep(
                    id = "sl_3",
                    orderNumber = 3,
                    issueTitle = "Solo Leveling Ch. 111–200 (Monarchs War & Side Stories)",
                    releaseYearOrDate = "2021–2023",
                    roleLabel = "Finale & Epilogue",
                    summary = "Shadow Monarch war ends and passes the torch to Sung Suho.",
                    publisher = "Manga / Global",
                    priceUsd = 9.99
                ),
                ReadingOrderStep(
                    id = "sl_4",
                    orderNumber = 4,
                    issueTitle = "Solo Leveling: Ragnarok Ch. 1+",
                    releaseYearOrDate = "2024–2026",
                    roleLabel = "Sequel",
                    summary = "Sung Suho awakens against the Outer Gods across dimensional rifts.",
                    publisher = "Manga / Global",
                    priceUsd = 9.99
                )
            )
        )
    )
}
