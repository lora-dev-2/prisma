package app.prisma.tv;

import android.content.Context;
import android.graphics.Typeface;

import java.io.File;

import app.prisma.tv.core.Config;
import app.prisma.tv.core.FontPick;

/**
 * Fontes da Prisma: Inter embutida (4 pesos) ou a fonte personalizada do usuário.
 * A personalizada fica em Android/data/app.prisma.tv/files/fonte.ttf|otf (não precisa de permissão;
 * o scripts\enviar-fonte.ps1 copia para lá). Se o arquivo falhar, volta para a Inter.
 */
final class Fonts {
    final Typeface light, medium, bold, heavy;

    private Fonts(Typeface light, Typeface medium, Typeface bold, Typeface heavy) {
        this.light = light; this.medium = medium; this.bold = bold; this.heavy = heavy;
    }

    static File customFile(Context c) {
        File dir = c.getExternalFilesDir(null);
        if (dir == null) return null;
        File ttf = new File(dir, "fonte.ttf"), otf = new File(dir, "fonte.otf");
        return ttf.exists() ? ttf : otf.exists() ? otf : null;
    }

    static Fonts load(Context c, Config cfg) {
        File f = "CUSTOM".equals(cfg.font) ? customFile(c) : null;
        if ("CUSTOM".equals(FontPick.choose(cfg.font, f != null, f != null ? f.length() : 0))) {
            try {
                Typeface t = Typeface.createFromFile(f);
                boolean bad = t == null || t == Typeface.DEFAULT || t.equals(Typeface.DEFAULT);
                if ("CUSTOM".equals(FontPick.afterLoad(bad))) {
                    return new Fonts(t, t, Typeface.create(t, Typeface.BOLD), Typeface.create(t, Typeface.BOLD));
                }
            } catch (RuntimeException ignored) {
                // arquivo inválido: segue com a Inter
            }
        }
        return new Fonts(c.getResources().getFont(R.font.inter_extralight), c.getResources().getFont(R.font.inter_medium),
                c.getResources().getFont(R.font.inter_bold), c.getResources().getFont(R.font.inter_extrabold));
    }
}
