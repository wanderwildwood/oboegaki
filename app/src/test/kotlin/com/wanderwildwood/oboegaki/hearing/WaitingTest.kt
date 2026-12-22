package com.wanderwildwood.oboegaki.hearing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class WaitingTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val stem = "2026-12-01 091500"

    @Test
    fun anEmptyFolderHasNothingWaiting() {
        assertFalse(anyWaiting(emptyList(), null))
        assertFalse(anyWaiting(listOf("$stem.wav"), null))
    }

    @Test
    fun aRecordingToBeHeardIsWaiting() {
        assertTrue(anyWaiting(listOf("$stem.wav", "$stem.target"), null))
    }

    @Test
    fun wordsWithNoNoteToGoInAreNot() {
        assertFalse(anyWaiting(listOf("$stem.target", "$stem.heard"), null))
    }

    @Test
    fun aRecordingCutShortIsWaitingButNotTheOneUnderWay() {
        val names = listOf("$stem.wav", "$stem.pending")
        assertTrue(anyWaiting(names, null))
        assertFalse(anyWaiting(names, stem))
        assertTrue(anyWaiting(names, "2026-12-01 091630"))
    }

    @Test
    fun writingReplacesWhatWasThereAndLeavesNothingBeside() {
        val file = File(temp.root, "$stem.heard")
        file.writeText("half a sen")
        writeWhole(file, "half a sentence, and the rest")
        assertEquals("half a sentence, and the rest", file.readText())
        assertEquals(listOf(file.name), temp.root.list()?.toList())
    }
}
