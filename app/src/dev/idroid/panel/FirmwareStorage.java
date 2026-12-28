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
        return dir(context, Device.current(context));
    }

    static File dir(Context context, Device device) {
        File removable = removableBase(context);
        if (removable == null) return new File(device.home(context), "firmware");
        String relative = context.getFilesDir().toPath()
                .relativize(device.home(context).toPath()).toString();
        return new File(new File(removable, relative), "firmware");
    }

    /** Move a device's removable download aside on the same volume for deferred deletion. */
    static void moveToTrash(Context context, Device device) {
        File firmware = dir(context, device);
        if (!removable(context) || !firmware.exists()) return;
        File trash = new File(firmware.getParentFile(), "firmware.deleting");
        FirmwareInstall.deleteTree(trash);
        if (!firmware.renameTo(trash)) {
            // If the card is read-only or the rename fails, leave the data intact.
            android.util.Log.w("iDroid", "cannot move removable firmware aside: " + firmware);
        }
    }

    static boolean finishDeleting(Context context) {
        boolean ok = true;
        File[] volumes = context.getExternalFilesDirs(null);
        if (volumes == null) return true;
        for (File volume : volumes) {
            if (volume == null || !Environment.isExternalStorageRemovable(volume)) continue;
            for (Device device : Device.listed()) {
                String relative = context.getFilesDir().toPath()
                        .relativize(device.home(context).toPath()).toString();
                File trash = new File(new File(volume, relative), "firmware.deleting");
                if (trash.exists() && !FirmwareInstall.deleteTree(trash)) ok = false;
            }
        }
        return ok;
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
