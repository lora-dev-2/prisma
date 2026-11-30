package app.prisma.tv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.View;

import app.prisma.tv.core.Wallpaper;

/** Tela inicial da Prisma. (Provisório da Tarefa 4: fundo + um painel de vidro.) */
public class HomeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Wallpaper wp = "dark".equals(getIntent().getStringExtra("wall")) ? Wallpaper.PRISMA_DARK : Wallpaper.PRISMA_LIGHT;
        setContentView(new Preview(this, wp));
    }

    @Override
    public void onBackPressed() {
        // Na tela inicial, Voltar não faz nada.
    }

    private static final class Preview extends View {
        private final Wallpaper wp;
        private final Glass glass;
        private Bitmap blur;

        Preview(Context c, Wallpaper wp) {
            super(c);
            this.wp = wp;
            glass = new Glass(c.getResources().getDisplayMetrics().density);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            blur = Wallpapers.blurred(wp, w, h);
            glass.setBackdrop(blur, w, h, wp.dark, wp.isSolid());
        }

        @Override protected void onDraw(Canvas c) {
            Wallpapers.draw(c, wp, getWidth(), getHeight());
            float d = getResources().getDisplayMetrics().density;
            RectF r = new RectF(getWidth() * 0.2f, getHeight() * 0.62f, getWidth() * 0.8f, getHeight() * 0.62f + 88 * d);
            glass.draw(c, r, 22 * d, 0, 0, 1f);
            glass.prismEdge(c, r, 22 * d);
            RectF b = new RectF(getWidth() - 40 * d - 42 * d, 30 * d, getWidth() - 40 * d, 30 * d + 42 * d);
            glass.draw(c, b, 21 * d, 0, 0, 1f);
        }
    }
}
