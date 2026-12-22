package com.wanderwildwood.oboegaki.hearing

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import com.wanderwildwood.oboegaki.MainActivity
import com.wanderwildwood.oboegaki.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/** What the service is up for. */
internal enum class Duty { RECORDING, WORKING, DOWNLOADING, NOTHING }

/** A recording comes first, then the work on finished ones ([jobs]), then the model's download. */
internal fun dutyOf(recording: Boolean, jobs: Int, downloading: Boolean): Duty = when {
    recording -> Duty.RECORDING
    jobs > 0 -> Duty.WORKING
    downloading -> Duty.DOWNLOADING
    else -> Duty.NOTHING
}

/**
 * Keeps the microphone while the screen is off or another app is in front. Android stops an
 * app hearing anything once it leaves the screen unless it says so with a notification, and a
 * thought spoken into a phone in a pocket is the point of a voice note.
 *
 * The notification says it is recording and has the one thing to do with it: stop. Then the
 * service stays, without the microphone, until the recording is turned into words: Android also
 * stops an app's work soon after it leaves the screen. It is the same service because one
 * recording in the background could not start another. It keeps a model's download going too.
 */
class RecordService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lock: PowerManager.WakeLock? = null
    private var shown = Duty.NOTHING
    private var lastStart = 0
    private var watching = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStart = startId
        when (intent?.action) {
            STOP -> Voice.end()
            // Shown even if the work is done by now: a service started for the foreground must.
            WORK -> if (!show(duty().takeIf { it != Duty.NOTHING } ?: Duty.WORKING)) {
                finish()
                return START_NOT_STICKY
            }
            else -> {
                show(Duty.RECORDING)
                Voice.begin(this)
            }
        }
        settle()
        // Follows the recording, however it ends (the Stop here, the one on the screen, or the
        // hour running out), and then the work.
        if (!watching) {
            watching = true
            scope.launch { merge(Voice.recording, Voice.jobs, Speech.state).collect { settle() } }
        }
        return START_NOT_STICKY
    }

    // The recording is read first: its job is counted from before it starts until its note is made.
    private fun duty(): Duty =
        dutyOf(Voice.recording.value != null, Voice.jobs.value, Speech.state.value is Speech.State.Downloading)

    private fun settle() {
        val duty = duty()
        // The microphone is taken only by a start from the screen, never again from here.
        if (duty == Duty.RECORDING && shown != Duty.RECORDING) return
        if (duty == Duty.NOTHING || (duty != shown && !show(duty))) finish()
    }

    /** The notification for [duty], and the processor kept awake for it. False if Android refuses. */
    private fun show(duty: Duty): Boolean {
        val microphone = duty == Duty.RECORDING
        val type = if (microphone) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        runCatching { startForeground(NOTIFICATION, notification(duty), type) }.onFailure {
            // A recording must not go on unseen; the work only waits for the app to be opened.
            if (microphone) throw it
            return false
        }
        if (duty != shown) {
            val held = lock ?: getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "oboegaki:recording")
                .apply { setReferenceCounted(false) }
                .also { lock = it }
            held.acquire(Recorder.LONGEST * 1000L + 60_000L)
        }
        shown = duty
        return true
    }

    /** Ends the service, unless it has just been started again and not yet heard of it. */
    private fun finish() {
        stopSelfResult(lastStart)
    }

    override fun onDestroy() {
        scope.cancel()
        lock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    private fun notification(duty: Duty): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.record_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, RecordService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val title = when (duty) {
            Duty.RECORDING -> R.string.record_notification
            Duty.DOWNLOADING -> R.string.record_notification_model
            else -> R.string.record_notification_working
        }
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(title))
            .setContentIntent(open)
            .setOngoing(true)
            .apply {
                if (duty == Duty.RECORDING) addAction(Notification.Action.Builder(null, getString(R.string.record_stop), stop).build())
            }
            .build()
    }

    companion object {
        private const val CHANNEL = "recording"
        // Clear of the reminders' notifications, which are numbered from 1.
        private const val NOTIFICATION = 20261221
        private const val STOP = "stop"
        private const val WORK = "work"

        fun start(context: Context) {
            context.startForegroundService(Intent(context, RecordService::class.java))
        }

        /**
         * Keeps the app going for the work in hand when it is left. Refused, the work goes on for
         * as long as Android lets it, and the rest waits for the app to be opened.
         */
        fun work(context: Context) {
            runCatching { context.startForegroundService(Intent(context, RecordService::class.java).setAction(WORK)) }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, RecordService::class.java).setAction(STOP))
        }
    }
}
