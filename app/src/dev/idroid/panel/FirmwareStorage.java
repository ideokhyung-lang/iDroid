// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.Context;
import android.os.Environment;

import java.io.File;

/**
 * Keeps the large, replaceable firmware download on an app-specific removable volume when
 * Android exposes one. The prepared guest root stays under files/: it needs POSIX permissions,
 * links and executable mappings that ordinary portable SD-card filesystems do not promise.
 */
final class FirmwareStorage {
    private FirmwareStorage() { }

    static File dir(Context context) {
        File removable = removableBase(context);
        return new File(removable != null ? removable : Kernel.home(context), "firmware");
    }

    static boolean removable(Context context) {
        return removableBase(context) != null;
    }

    static long availableBytes(Context context) {
        File base = removableBase(context);
        return base == null ? 0 : new File(base, "firmware").getUsableSpace();
    }

    private static File removableBase(Context context) {
        File[] dirs = context.getExternalFilesDirs(null);
        if (dirs == null) return null;
        File best = null;
        long bestSpace = -1;
        for (File dir : dirs) {
            if (dir == null || !Environment.isExternalStorageRemovable(dir)
                    || !Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir)))
                continue;
            File firmware = new File(dir, "firmware");
            if ((!firmware.isDirectory() && !firmware.mkdirs()) || !firmware.canWrite()) continue;
            long space = firmware.getUsableSpace();
            if (space > bestSpace) {
                best = dir;
                bestSpace = space;
            }
        }
        return best;
    }
}
