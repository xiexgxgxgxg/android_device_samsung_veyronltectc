/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock.style;

import android.content.Context;

public class WatchStyleManager {

    private static WatchStyleManager sInstance;

    private WatchStyleManager() {
    }

    public static synchronized WatchStyleManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new WatchStyleManager();
        }
        return sInstance;
    }

    /**
     * The style classes call {@code setContentView} on their context, so the
     * activity context has to be passed in every time (the stock manager does
     * the same: it keeps the activity it was created with).
     */
    public WatchStyle getWatchStyle(Context context, int style) {
        switch (style) {
            case 0:
                return new DualWatchStyle(context);
            case 1:
                return new PearlGoldWatchStyle(context);
            case 2:
                return new TitanBlackWatchStyle(context);
            case 3:
                return new SawtoothWatchStyle(context);
            case 4:
                return new DarkMoonWatchStyle(context);
            case 5:
                return new LightMoonWatchStyle(context);
            default:
                return new SawtoothWatchStyle(context);
        }
    }
}
