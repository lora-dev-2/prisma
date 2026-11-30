package app.prisma.tv;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;

/**
 * Caixas que ainda precisam ser do sistema (digitar a cidade, capturar a tecla): no tema da Prisma
 * (claro ou escuro) e com cantos arredondados, em vez da caixa cinza padrão do Android.
 */
final class Dialogs {
    private Dialogs() { }

    static AlertDialog.Builder builder(Context c, boolean dark) {
        return new AlertDialog.Builder(c, dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert);
    }

    static AlertDialog show(AlertDialog.Builder b, boolean dark) {
        AlertDialog d = b.create();
        if (d.getWindow() != null) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(dark ? 0xF2172540 : 0xFAF7F8FB);
            bg.setCornerRadius(24 * d.getContext().getResources().getDisplayMetrics().density);
            d.getWindow().setBackgroundDrawable(bg);
        }
        d.show();
        return d;
    }
}
