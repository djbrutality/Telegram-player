package app.recit.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterNamingTest {

    @Test fun emptyTitlesAreNumbered() {
        assertEquals(
            listOf("Chapitre 1", "Chapitre 2", "Chapitre 3"),
            ChapterNaming.autoTitles(listOf(null, "", "  "), "Natalie Barelli", "La femme au foyer"),
        )
    }

    @Test fun titlesEqualToAuthorOrBookAreNumbered() {
        assertEquals(
            listOf("Chapitre 1", "Chapitre 2"),
            ChapterNaming.autoTitles(listOf("Natalie Barelli", "02 - La femme au foyer"), "Natalie Barelli", "La femme au foyer"),
        )
    }

    @Test fun identicalTitlesAreNumbered() {
        assertEquals(
            listOf("Chapitre 1", "Chapitre 2"),
            ChapterNaming.autoTitles(listOf("Piste", "Piste"), null, null),
        )
    }

    @Test fun usableTitlesAreKept() {
        assertEquals(
            listOf("Prologue", "Le départ"),
            ChapterNaming.autoTitles(listOf("Prologue", "Le départ"), "Auteur", "Livre"),
        )
    }
}
