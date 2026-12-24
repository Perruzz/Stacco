import android.app.WallpaperManager;
import android.content.Context;
import android.os.Looper;
import java.io.FileInputStream;

/**
 * Sets the wallpaper of the emulator, home and lock screen, from the shell (see `wallpaper` in emu.sh):
 *   CLASSPATH=/data/local/tmp/setwallpaper.dex app_process / SetWallpaper /data/local/tmp/wall.png
 */
public class SetWallpaper {
    public static void main(String[] args) throws Exception {
        Looper.prepareMainLooper();
        Class<?> thread = Class.forName("android.app.ActivityThread");
        Object main = thread.getMethod("systemMain").invoke(null);
        Context context = (Context) thread.getMethod("getSystemContext").invoke(main);
        try (FileInputStream in = new FileInputStream(args[0])) {
            WallpaperManager.getInstance(context).setStream(in, null, true, WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK);
        }
        System.out.println("wallpaper set");
        System.exit(0);
    }
}
