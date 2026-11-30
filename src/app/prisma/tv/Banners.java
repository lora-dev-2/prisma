package app.prisma.tv;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.LruCache;

/**
 * Imagem de cada app para a dock: o banner de TV do próprio app (cores da marca),
 * ou, se não houver, o ícone no centro de um cartão branco. Decodificado já no tamanho do cartão.
 */
final class Banners {
    private final Context ctx;
    private final PackageManager pm;
    private final LruCache<String, Bitmap> cache = new LruCache<>(12);

    Banners(Context c) { ctx = c; pm = c.getPackageManager(); }

    static Intent launchIntent(PackageManager pm, String pkg) {
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        return i;
    }

    /** Cartão pronto, já com os cantos arredondados (a dock só copia o bitmap, sem recortar a cada quadro). */
    Bitmap load(String pkg, int wPx, int hPx, boolean whiteCard, float radiusPx) {
        String key = pkg + "@" + wPx + "x" + hPx + (whiteCard ? "w" : "b") + radiusPx;
        Bitmap b = cache.get(key);
        if (b != null && !b.isRecycled()) return b;
        Bitmap flat = draw(pkg, wPx, hPx, whiteCard);
        Bitmap out = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        p.setShader(new BitmapShader(flat, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(out).drawRoundRect(new RectF(0, 0, wPx, hPx), radiusPx, radiusPx, p);
        flat.recycle();
        cache.put(key, out);
        return out;
    }

    private Bitmap draw(String pkg, int wPx, int hPx, boolean whiteCard) {
        Drawable banner = whiteCard ? null : bannerOf(pkg);
        Bitmap out = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        if (banner != null) {
            banner.setBounds(0, 0, wPx, hPx);
            banner.draw(c);
        } else {
            c.drawColor(Color.WHITE);
            Drawable icon = iconOf(pkg);
            if (icon != null) {
                int s = (int) (hPx * 0.56f);
                int l = (wPx - s) / 2, t = (hPx - s) / 2;
                icon.setBounds(l, t, l + s, t + s);
                icon.draw(c);
            }
        }
        return out;
    }

    String label(String pkg) {
        try { return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(); }
        catch (PackageManager.NameNotFoundException e) { return pkg; }
    }

    void clear() { cache.evictAll(); }

    private Drawable bannerOf(String pkg) {
        try {
            Intent i = launchIntent(pm, pkg);
            if (i != null && i.getComponent() != null) {
                ActivityInfo ai = pm.getActivityInfo(i.getComponent(), 0);
                Drawable d = ai.loadBanner(pm);
                if (d != null) return d;
            }
            return pm.getApplicationBanner(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    private Drawable iconOf(String pkg) {
        try { return pm.getApplicationIcon(pkg); } catch (Exception e) { return null; }
    }
}
