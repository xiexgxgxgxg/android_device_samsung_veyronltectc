//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.content.Context
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaCodec
import android.telephony.Rlog

object SipAudioRecordStarter {
    fun startForImsUplink(
        logTag: String,
        context: Context,
        audioRecord: AudioRecord,
        encoder: MediaCodec
    ): Int? {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return null
        val previousAudioMode = audioManager.mode
        // Audio mode is owned by Telecom (the call route state machine).  Do
        // not set it here: AudioDeviceBroker prefers the mode owner's
        // speakerphone preference, and taking ownership would make the in-call
        // speaker button ineffective.
        // The compress-voip usecase owns the output device, so the capture mic
        // must match the route Telecom/PWM has chosen before the input opens.
        SipAudioRecordRouting.pinBuiltinMic(
            logTag = logTag,
            context = context,
            audioRecord = audioRecord
        )
        try {
            audioRecord.startRecording()
        } catch (t: Throwable) {
            Rlog.e(logTag, "AudioRecord.startRecording failed", t)
            try {
                audioRecord.release()
            } catch (_: Throwable) {
            }
            try {
                encoder.stop()
            } catch (_: Throwable) {
            }
            try {
                encoder.release()
            } catch (_: Throwable) {
            }
            return null
        }
        Rlog.d(
            logTag,
            "AudioRecord started, state=${audioRecord.recordingState} " +
                "audioMode=${audioManager.mode} (was $previousAudioMode) " +
                "preferredDevice=${audioRecord.preferredDevice?.type}"
        )
        return previousAudioMode
    }
}
