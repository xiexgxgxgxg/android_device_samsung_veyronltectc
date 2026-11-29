/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.coverclock.style;

import android.content.Context;

public class WatchStyleManager {

    private static WatchStyleManager sInstance;

    private final Context mContext;

    private WatchStyleManager(Context context) {
        mContext = context.getApplicationContext();
    }

    public static synchronized WatchStyleManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new WatchStyleManager(context);
        }
        return sInstance;
    }

    public WatchStyle getWatchStyle(int style) {
        switch (style) {
            case 0:
                return new DualWatchStyle(mContext);
            case 1:
                return new PearlGoldWatchStyle(mContext);
            case 2:
                return new TitanBlackWatchStyle(mContext);
            case 3:
                return new SawtoothWatchStyle(mContext);
            case 4:
                return new DarkMoonWatchStyle(mContext);
            case 5:
                return new LightMoonWatchStyle(mContext);
            default:
                return new SawtoothWatchStyle(mContext);
        }
    }
}
