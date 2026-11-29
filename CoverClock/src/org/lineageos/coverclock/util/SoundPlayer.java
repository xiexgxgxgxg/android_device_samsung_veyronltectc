/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock.util;

import android.content.Context;
import android.media.MediaPlayer;

/** Tiny wrapper around the stock clock sounds. */
public class SoundPlayer {

    private MediaPlayer mPlayer;
    private int mSoundFile;

    public void setSoundFile(int soundFile) {
        mSoundFile = soundFile;
    }

    public void prepare(Context context) {
        try {
            mPlayer = MediaPlayer.create(context, mSoundFile);
            if (mPlayer != null) {
                mPlayer.setVolume(1.0f, 1.0f);
            }
        } catch (Throwable t) {
            mPlayer = null;
        }
    }

    public void play() {
        if (mPlayer == null) {
            return;
        }
        try {
            if (mPlayer.isPlaying()) {
                mPlayer.seekTo(0);
            } else {
                mPlayer.start();
            }
        } catch (Throwable ignored) {
            // a dropped tick is harmless
        }
    }

    public void stop() {
        if (mPlayer != null) {
            try {
                mPlayer.stop();
            } catch (Throwable ignored) {
            }
            mPlayer.release();
            mPlayer = null;
        }
    }
}
