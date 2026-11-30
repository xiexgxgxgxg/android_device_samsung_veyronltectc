// SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioRecord
import android.telephony.Rlog
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Keeps the capture microphone in sync with the call output route.
 *
 * The 6.0.1 Samsung audio HAL opens a compress-voip (DSP voice) capture usecase
 * for our VOICE_COMMUNICATION record.  That usecase owns the output device and
 * the PCM playback stream is pinned to it, so a plain
 * AudioManager.setSpeakerphoneOn() only changes adev->out_device; the HAL then
 * logs "in/out device same with usecase" and never re-applies the mixer path.
 * Changing the record's preferred device (main mic <-> back mic) makes the HAL
 * re-select the voip usecase with the new output device, which re-applies
 * voip-call / voip-call speaker and therefore moves the downlink too.  This is
 * also the mic the framework itself picks for earpiece (bottom mic) and
 * speaker (back mic), so no extra audio processing is lost.
 *
 * Audio mode and the speakerphone state are owned by Telecom and by the
 * framework lid policy (PhoneWindowManager); this class only follows
 * ACTION_SPEAKERPHONE_STATE_CHANGED.  All writes are serialized on one thread
 * and a short settle delay lets the output route reach the HAL before the
 * capture side is switched, which avoids double route restarts / pops.
 */
object SipCallAudioRouting {
    private const val POLL_INTERVAL_MS = 1_000L
    private const val ROUTE_SETTLE_MS = 80L

    fun start(
        logTag: String,
        context: Context,
        audioRecord: AudioRecord,
        callStopped: AtomicBoolean,
        callGeneration: AtomicInteger,
        generation: Int
    ) {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return
        val wakeUps = LinkedBlockingQueue<Boolean>()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == AudioManager.ACTION_SPEAKERPHONE_STATE_CHANGED) {
                    wakeUps.offer(true)
                }
            }
        }
        context.registerReceiver(receiver,
            IntentFilter(AudioManager.ACTION_SPEAKERPHONE_STATE_CHANGED))

        val thread = Thread {
            var lastMicKey = micKey(audioRecord.preferredDevice)
            try {
                while (!callStopped.get() && callGeneration.get() == generation) {
                    // Wake on a speakerphone change, otherwise poll slowly as a
                    // fallback for a missed broadcast.
                    wakeUps.poll(POLL_INTERVAL_MS, TimeUnit.MILLISECONDS)
                    if (callStopped.get() || callGeneration.get() != generation) break
                    if (!canTakeRoute(audioManager)) continue
                    val wantBack = audioManager.isSpeakerphoneOn
                    val mic = findBuiltinMic(audioManager, back = wantBack) ?: continue
                    val key = micKey(mic) ?: continue
                    if (key == lastMicKey) continue
                    // Let the output route (and the speaker amp) settle before
                    // touching the capture side.
                    Thread.sleep(ROUTE_SETTLE_MS)
                    if (callStopped.get() || callGeneration.get() != generation) break
                    audioRecord.preferredDevice = mic
                    lastMicKey = key
                    Rlog.d(logTag, "Call audio: ${if (wantBack) "back" else "main"} mic " +
                        "addr=${mic.address} speakerphone=$wantBack")
                }
            } catch (e: InterruptedException) {
                // call ended
            } catch (t: Throwable) {
                Rlog.w(logTag, "Call audio routing stopped", t)
            } finally {
                try {
                    context.unregisterReceiver(receiver)
                } catch (_: Throwable) {
                }
            }
        }
        thread.name = "SipCallAudioRouting"
        thread.isDaemon = true
        thread.start()
    }

    private fun micKey(device: AudioDeviceInfo?): String? {
        return device?.let { "${it.type}:${it.address}" }
    }

    /**
     * The earpiece route uses the bottom (main) microphone and the loudspeaker
     * route uses the back microphone, matching the framework's own choice.
     */
    fun findBuiltinMic(audioManager: AudioManager, back: Boolean): AudioDeviceInfo? {
        val mics = try {
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                .filter { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        } catch (t: Throwable) {
            return null
        }
        if (mics.isEmpty()) return null
        val wantedAddress = if (back) "back" else "bottom"
        mics.firstOrNull { it.address == wantedAddress }?.let { return it }
        if (mics.size == 1) return mics[0]
        // Address strings are missing on some builds: fall back to the order
        // the framework reports (bottom microphone first).
        return if (back) mics.lastOrNull() else mics.firstOrNull()
    }

    private fun canTakeRoute(audioManager: AudioManager): Boolean {
        val outputs = try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        } catch (t: Throwable) {
            return true
        }
        return outputs.none { device ->
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
    }
}
