package app.prisma.tv;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

import java.util.List;

/**
 * "Tocando agora". O Android só deixa ler as sessões de mídia de quem é ouvinte de notificações.
 * O serviço fica DESLIGADO no manifest e só é ligado quando o usuário ativa o item nos ajustes.
 * Não lê notificações: só o título do que está tocando.
 */
public class NowPlaying extends NotificationListenerService {

    /** {app, título} do que está tocando, ou null. */
    static String[] current(Context c) {
        try {
            MediaSessionManager m = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> list = m.getActiveSessions(new ComponentName(c, NowPlaying.class));
            for (MediaController mc : list) {
                PlaybackState st = mc.getPlaybackState();
                if (st == null || st.getState() != PlaybackState.STATE_PLAYING) continue;
                MediaMetadata md = mc.getMetadata();
                String title = md == null ? null : md.getString(MediaMetadata.METADATA_KEY_TITLE);
                PackageManager pm = c.getPackageManager();
                String app;
                try { app = pm.getApplicationLabel(pm.getApplicationInfo(mc.getPackageName(), 0)).toString(); }
                catch (Exception e) { app = mc.getPackageName(); }
                return new String[] { app, title == null ? "" : title, mc.getPackageName() };
            }
        } catch (SecurityException e) {
            // acesso a notificações não liberado
        }
        return null;
    }

    /**
     * Em aparelhos marcados como de pouca memória (ro.config.low_ram, ex.: Mi TV Stick), o Android
     * não liga ouvintes de notificação nem com a permissão dada. Aí o item fica indisponível.
     */
    static boolean supported(Context c) {
        android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        return am == null || !am.isLowRamDevice();
    }

    /** O acesso está liberado? (senão o item fica escondido) */
    static boolean allowed(Context c) {
        try {
            MediaSessionManager m = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
            m.getActiveSessions(new ComponentName(c, NowPlaying.class));
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    /** Liga/desliga o componente junto com o item dos ajustes. */
    static void setEnabled(Context c, boolean on) {
        c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, NowPlaying.class),
                on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }
}
