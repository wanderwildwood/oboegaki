package com.wanderwildwood.oboegaki.hearing

import org.junit.Assert.assertEquals
import org.junit.Test

class DutyTest {

    @Test
    fun aRecordingComesBeforeEverythingElse() {
        assertEquals(Duty.RECORDING, dutyOf(recording = true, jobs = 2, downloading = true))
    }

    @Test
    fun aRecordingThatHasStoppedIsStillWorkedOn() {
        assertEquals(Duty.WORKING, dutyOf(recording = false, jobs = 1, downloading = false))
        assertEquals(Duty.WORKING, dutyOf(recording = false, jobs = 1, downloading = true))
    }

    @Test
    fun aDownloadAloneKeepsItUp() {
        assertEquals(Duty.DOWNLOADING, dutyOf(recording = false, jobs = 0, downloading = true))
    }

    @Test
    fun nothingLeftEndsIt() {
        assertEquals(Duty.NOTHING, dutyOf(recording = false, jobs = 0, downloading = false))
    }
}
