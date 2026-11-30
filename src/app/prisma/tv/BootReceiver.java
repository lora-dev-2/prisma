package app.prisma.tv;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Ao ligar a TV, abre a Prisma (com a abertura animada). Cobre TVs que ligam na última entrada
 * ou no canal (ex.: TCL). No Android 9 um app ainda pode abrir uma tela a partir do BOOT_COMPLETED.
 */
public class BootReceiver extends BroadcastReceiver {
    static final String EXTRA_INTRO = "app.prisma.tv.INTRO";

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        if (!Prefs.load(c).bootToHome) return;
        Intent home = new Intent(c, HomeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                .putExtra(EXTRA_INTRO, true);
        try { c.startActivity(home); } catch (Exception ignored) { }
    }
}
