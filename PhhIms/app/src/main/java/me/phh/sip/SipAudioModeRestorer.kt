//SPDX-License-Identifier: GPL-2.0
package me.phh.sip

import android.content.Context
import android.telephony.Rlog

object SipAudioModeRestorer {
    fun restoreAfterImsCall(
        logTag: String,
        @Suppress("UNUSED_PARAMETER") context: Context,
        reason: String,
        @Suppress("UNUSED_PARAMETER") previousMode: Int? = null
    ) {
        // Audio mode belongs to Telecom's CallAudioModeStateMachine while a
        // call is up, and to AudioService afterwards.  PhhIms must not restore
        // it: doing so would steal mode ownership from Telecom and make the
        // in-call speakerphone route ineffective.
        Rlog.d(logTag, "Audio mode restore skipped (owned by Telecom): reason=$reason")
    }
}
