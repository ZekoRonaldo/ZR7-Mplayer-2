package com.example.audioplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomListsTest {

    private fun track(
        id: Long,
        title: String,
        artist: String = "Amr Diab",
        album: String = "Nour El Ain",
        genre: String? = "Arabic",
        rating: Int = 0,
        playCount: Int = 0,
        favourite: Boolean = false
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = 200_000L,
        filePath = "/music/" + id + ".mp3",
        genre = genre,
        rating = rating,
        playCount = playCount,
        isFavorite = favourite
    )

    private val library = listOf(
        track(1, "Nour El Ain", rating = 5, playCount = 12),
        track(2, "Tamally Maak", rating = 3, playCount = 0, favourite = true),
        track(3, "Habibi", artist = "Other", genre = "Rock", rating = 0, playCount = 2)
    )

    private fun list(rules: List<CustomLists.Rule>, all: Boolean = true) =
        CustomLists.CustomList(id = "x", name = "Test", rules = rules, matchAll = all)

    @Test
    fun aRatingRuleKeepsTheTracksAtThatRatingOrAbove() {
        val rules = listOf(CustomLists.Rule(CustomLists.Field.RATING, CustomLists.Match.AT_LEAST, "4"))
        assertEquals(listOf(1L), CustomLists.tracks(list(rules), library).map { it.id })
    }

    @Test
    fun anArtistRuleIgnoresCaseAndAccents() {
        val rules = listOf(CustomLists.Rule(CustomLists.Field.ARTIST, CustomLists.Match.IS, "amr diab"))
        assertEquals(listOf(1L, 2L), CustomLists.tracks(list(rules), library).map { it.id }.sorted())
    }

    @Test
    fun allRulesMeansEveryOneOfThem() {
        val rules = listOf(
            CustomLists.Rule(CustomLists.Field.ARTIST, CustomLists.Match.IS, "amr diab"),
            CustomLists.Rule(CustomLists.Field.RATING, CustomLists.Match.AT_LEAST, "4")
        )
        assertEquals(listOf(1L), CustomLists.tracks(list(rules, all = true), library).map { it.id })
    }

    @Test
    fun anyRuleMeansOneIsEnough() {
        val rules = listOf(
            CustomLists.Rule(CustomLists.Field.GENRE, CustomLists.Match.CONTAINS, "rock"),
            CustomLists.Rule(CustomLists.Field.RATING, CustomLists.Match.AT_LEAST, "5")
        )
        assertEquals(
            listOf(1L, 3L),
            CustomLists.tracks(list(rules, all = false), library).map { it.id }.sorted()
        )
    }

    @Test
    fun anEmptyListHoldsNothingRatherThanEverything() {
        assertTrue(CustomLists.tracks(list(emptyList()), library).isEmpty())
    }

    @Test
    fun aListWithNoRulesOrNoNameCannotBeSaved() {
        assertEquals("A list needs a name.", CustomLists.problem("  ", emptyList()))
        assertEquals("A list needs at least one rule.", CustomLists.problem("Rock", emptyList()))
        assertEquals(
            "Rating needs a number, not high.",
            CustomLists.problem(
                "Rock",
                listOf(CustomLists.Rule(CustomLists.Field.RATING, CustomLists.Match.AT_LEAST, "high"))
            )
        )
        assertNull(
            CustomLists.problem(
                "Rock",
                listOf(CustomLists.Rule(CustomLists.Field.GENRE, CustomLists.Match.CONTAINS, "rock"))
            )
        )
    }

    @Test
    fun theSummaryReadsAsTheRulesDo() {
        val rules = listOf(
            CustomLists.Rule(CustomLists.Field.RATING, CustomLists.Match.AT_LEAST, "4"),
            CustomLists.Rule(CustomLists.Field.GENRE, CustomLists.Match.CONTAINS, "rock")
        )
        assertEquals("Rating is at least 4 and Genre contains rock", list(rules).summary)
        assertEquals(
            "any of: Rating is at least 4 or Genre contains rock",
            list(rules, all = false).summary
        )
    }
}
