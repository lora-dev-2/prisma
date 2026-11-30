package app.prisma.tv;

import android.content.Context;

import app.prisma.tv.core.TextScale;

/** Medidas comuns das telas da Prisma. */
final class Ui {
    private Ui() { }

    /** Margem segura do Android TV (TVs que cortam a borda da imagem): 48 dp nas laterais, 27 dp em cima e embaixo. */
    static final float SAFE_H = 48, SAFE_V = 27;

    /** Tamanho de fonte escolhido nas configurações da TV (0,85–1,3). */
    static float fontScale(Context c) { return TextScale.of(c.getResources().getConfiguration().fontScale); }
}