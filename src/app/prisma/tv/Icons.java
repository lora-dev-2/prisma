package app.prisma.tv;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Ícones de linha desenhados em código (sem imagens no APK). Tamanho = lado do quadrado. */
final class Icons {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();

    Icons() {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    /**
     * Tipos: 'w' Wi-Fi, 'b' Bluetooth, 'g' ajustes, 'i' entradas/TV, 'v' volume, 'd' tela, 'k' relógio,
     * 'h' lista, 'e' calendário, 'l' controles deslizantes, 'x' armazenamento, 'a' apps, '*' estrela,
     * '<' voltar/esquerda, '>' direita, '-' tirar, 'o' esconder, 'j' informações;
     * clima: 's' sol, 'm' lua, 'p' parcial, 'c' nuvem, 'f' neblina, 'r' chuva, 'n' neve, 't' tempestade.
     */
    void draw(Canvas c, char type, float cx, float cy, float size, int color) {
        float u = size / 24f; // grade de 24 unidades, centrada
        float x0 = cx - 12 * u, y0 = cy - 12 * u;
        p.setColor(color);
        p.setStrokeWidth(2f * u);
        p.setStyle(Paint.Style.STROKE);
        path.reset();
        switch (type) {
            case 'w':
                arc(c, x0, y0, u, 12, 20, 10, 205, 130);
                arc(c, x0, y0, u, 12, 20, 6.5f, 210, 120);
                arc(c, x0, y0, u, 12, 20, 3f, 215, 110);
                dot(c, x0 + 12 * u, y0 + 20 * u, 1.3f * u);
                break;
            case 'b':
                line(x0, y0, u, 7, 7, 17, 17); line(x0, y0, u, 17, 17, 12, 22); line(x0, y0, u, 12, 22, 12, 2);
                line(x0, y0, u, 12, 2, 17, 7); line(x0, y0, u, 17, 7, 7, 17);
                c.drawPath(path, p);
                break;
            case 'g':
                c.drawCircle(cx, cy, 3.2f * u, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float ix = (float) Math.cos(a), iy = (float) Math.sin(a);
                    c.drawLine(cx + ix * 6.5f * u, cy + iy * 6.5f * u, cx + ix * 9.5f * u, cy + iy * 9.5f * u, p);
                }
                c.drawCircle(cx, cy, 6.5f * u, p);
                break;
            case 'i': case 'd':
                r.set(x0 + 3 * u, y0 + 5 * u, x0 + 21 * u, y0 + 17 * u);
                c.drawRoundRect(r, 2 * u, 2 * u, p);
                c.drawLine(x0 + 8 * u, y0 + 21 * u, x0 + 16 * u, y0 + 21 * u, p);
                if (type == 'i') c.drawLine(cx, y0 + 17 * u, cx, y0 + 21 * u, p);
                break;
            case 'v':
                line(x0, y0, u, 11, 5, 6, 9); line(x0, y0, u, 6, 9, 2, 9); line(x0, y0, u, 2, 9, 2, 15);
                line(x0, y0, u, 2, 15, 6, 15); line(x0, y0, u, 6, 15, 11, 19); line(x0, y0, u, 11, 19, 11, 5);
                c.drawPath(path, p);
                arc(c, x0, y0, u, 13, 12, 4, -50, 100);
                arc(c, x0, y0, u, 13, 12, 8, -50, 100);
                break;
            case 'k':
                c.drawCircle(cx, cy, 9 * u, p);
                c.drawLine(cx, cy, cx, cy - 5 * u, p); c.drawLine(cx, cy, cx + 3 * u, cy + 3 * u, p);
                break;
            case 'h':
                c.drawLine(x0 + 4 * u, y0 + 7 * u, x0 + 20 * u, y0 + 7 * u, p);
                c.drawLine(x0 + 4 * u, y0 + 12 * u, x0 + 20 * u, y0 + 12 * u, p);
                c.drawLine(x0 + 4 * u, y0 + 17 * u, x0 + 14 * u, y0 + 17 * u, p);
                break;
            case 'x':
                r.set(x0 + 4 * u, y0 + 3 * u, x0 + 20 * u, y0 + 9 * u); c.drawOval(r, p);
                c.drawLine(x0 + 4 * u, y0 + 6 * u, x0 + 4 * u, y0 + 18 * u, p);
                c.drawLine(x0 + 20 * u, y0 + 6 * u, x0 + 20 * u, y0 + 18 * u, p);
                r.set(x0 + 4 * u, y0 + 15 * u, x0 + 20 * u, y0 + 21 * u); c.drawArc(r, 0, 180, false, p);
                break;
            case 'a':
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
                    r.set(x0 + (4 + 9 * i) * u, y0 + (4 + 9 * j) * u, x0 + (11 + 9 * i) * u, y0 + (11 + 9 * j) * u);
                    c.drawRoundRect(r, 1.5f * u, 1.5f * u, p);
                }
                break;
            case '*':
                for (int i = 0; i < 5; i++) {
                    double a = -Math.PI / 2 + i * 4 * Math.PI / 5;
                    float px = cx + (float) Math.cos(a) * 9 * u, py = cy + 1 * u + (float) Math.sin(a) * 9 * u;
                    if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
                }
                path.close(); c.drawPath(path, p);
                break;
            case '<':
                line(x0, y0, u, 14, 6, 8, 12); line(x0, y0, u, 8, 12, 14, 18); c.drawPath(path, p);
                c.drawLine(x0 + 8 * u, cy, x0 + 20 * u, cy, p);
                break;
            case '>':
                line(x0, y0, u, 10, 6, 16, 12); line(x0, y0, u, 16, 12, 10, 18); c.drawPath(path, p);
                c.drawLine(x0 + 4 * u, cy, x0 + 16 * u, cy, p);
                break;
            case 'e': // calendário
                r.set(x0 + 3 * u, y0 + 5 * u, x0 + 21 * u, y0 + 21 * u);
                c.drawRoundRect(r, 2.5f * u, 2.5f * u, p);
                c.drawLine(x0 + 3 * u, y0 + 10 * u, x0 + 21 * u, y0 + 10 * u, p);
                c.drawLine(x0 + 8 * u, y0 + 3 * u, x0 + 8 * u, y0 + 7 * u, p);
                c.drawLine(x0 + 16 * u, y0 + 3 * u, x0 + 16 * u, y0 + 7 * u, p);
                dot(c, x0 + 8 * u, y0 + 15 * u, 1.2f * u); dot(c, x0 + 12 * u, y0 + 15 * u, 1.2f * u); dot(c, x0 + 16 * u, y0 + 15 * u, 1.2f * u);
                break;
            case 'l': // controles deslizantes
                for (int k = 0; k < 3; k++) {
                    float ly = y0 + (6 + 6 * k) * u, kx = x0 + (k == 1 ? 15 : 9) * u;
                    c.drawLine(x0 + 3 * u, ly, x0 + 21 * u, ly, p);
                    Paint.Style st = p.getStyle(); p.setStyle(Paint.Style.FILL);
                    int col = p.getColor(); c.drawCircle(kx, ly, 2.6f * u, p); p.setColor(col); p.setStyle(st);
                }
                break;
            case '-': // tirar (círculo com traço)
                c.drawCircle(cx, cy, 9 * u, p);
                c.drawLine(x0 + 8 * u, cy, x0 + 16 * u, cy, p);
                break;
            case 'o': // esconder (olho riscado)
                r.set(x0 + 2 * u, y0 + 6 * u, x0 + 22 * u, y0 + 18 * u);
                c.drawOval(r, p);
                c.drawCircle(cx, cy, 3 * u, p);
                c.drawLine(x0 + 4 * u, y0 + 20 * u, x0 + 20 * u, y0 + 4 * u, p);
                break;
            case 'j': // informações
                c.drawCircle(cx, cy, 9 * u, p);
                c.drawLine(cx, y0 + 11 * u, cx, y0 + 17 * u, p);
                dot(c, cx, y0 + 7.5f * u, 1.3f * u);
                break;
            case 's':
                c.drawCircle(cx, cy, 4.5f * u, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    c.drawLine(cx + (float) Math.cos(a) * 7.5f * u, cy + (float) Math.sin(a) * 7.5f * u,
                            cx + (float) Math.cos(a) * 10 * u, cy + (float) Math.sin(a) * 10 * u, p);
                }
                break;
            case 'm':
                r.set(x0 + 4 * u, y0 + 4 * u, x0 + 20 * u, y0 + 20 * u);
                path.addArc(r, 60, 270);
                c.drawPath(path, p);
                break;
            case 'p':
                c.drawCircle(x0 + 9 * u, y0 + 9 * u, 4 * u, p);
                cloud(c, x0, y0 + 3 * u, u);
                break;
            case 'r': case 'n': case 't': case 'f':
                cloud(c, x0, y0 - 3 * u, u);
                for (int i = 0; i < 3; i++) {
                    float lx = x0 + (7 + 5 * i) * u;
                    if (type == 'r') c.drawLine(lx, y0 + 17 * u, lx - 1.5f * u, y0 + 21 * u, p);
                    else if (type == 'n') dot(c, lx, y0 + 19 * u, 1.2f * u);
                    else if (type == 'f') c.drawLine(x0 + 4 * u, y0 + (16 + 3 * i) * u, x0 + 20 * u, y0 + (16 + 3 * i) * u, p);
                }
                if (type == 't') { line(x0, y0, u, 13, 15, 10, 19); line(x0, y0, u, 10, 19, 14, 19); line(x0, y0, u, 14, 19, 11, 23); c.drawPath(path, p); }
                break;
            default: // 'c' nuvem
                cloud(c, x0, y0, u);
        }
    }

    private void cloud(Canvas c, float x0, float y0, float u) {
        path.reset();
        path.moveTo(x0 + 7 * u, y0 + 18 * u);
        path.lineTo(x0 + 18 * u, y0 + 18 * u);
        r.set(x0 + 14 * u, y0 + 10 * u, x0 + 22 * u, y0 + 18 * u); path.arcTo(r, 90, -180);
        r.set(x0 + 8 * u, y0 + 6 * u, x0 + 18 * u, y0 + 16 * u); path.arcTo(r, -20, -160);
        r.set(x0 + 3 * u, y0 + 11 * u, x0 + 10 * u, y0 + 18 * u); path.arcTo(r, -90, -180);
        path.close();
        c.drawPath(path, p);
        path.reset();
    }

    private void arc(Canvas c, float x0, float y0, float u, float cx, float cy, float rad, float start, float sweep) {
        r.set(x0 + (cx - rad) * u, y0 + (cy - rad) * u, x0 + (cx + rad) * u, y0 + (cy + rad) * u);
        c.drawArc(r, start, sweep, false, p);
    }

    private void line(float x0, float y0, float u, float ax, float ay, float bx, float by) {
        path.moveTo(x0 + ax * u, y0 + ay * u);
        path.lineTo(x0 + bx * u, y0 + by * u);
    }

    private void dot(Canvas c, float x, float y, float rad) {
        Paint.Style s = p.getStyle();
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x, y, rad, p);
        p.setStyle(s);
    }
}
