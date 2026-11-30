package app.prisma.tv.core;

/** Frases do leitor de tela (TalkBack). Puro Java para ser testado no PC. */
public final class Spoken {
    private Spoken() { }

    /** Cartão da dock: nome e posição ("YouTube, 2 de 5"). index começa em 0. */
    public static String dockApp(String label, int index, int total) {
        return label + ", " + (index + 1) + " de " + total;
    }

    /** Bloco da Central de Controle: título e o texto de baixo. */
    public static String tile(String title, String sub) {
        return empty(sub) ? title : title + ", " + sub;
    }

    /** Linha dos ajustes: nome e valor atual. */
    public static String setting(String title, String value) {
        return empty(value) ? title : title + ": " + value;
    }

    /** Resumo da tela inicial: hora, data e clima, cada parte só se estiver na tela. */
    public static String home(String time, String date, Integer temp, String sky, String city) {
        StringBuilder b = new StringBuilder(time).append('.');
        if (!empty(date)) b.append(' ').append(date).append('.');
        if (temp != null) {
            int t = temp;
            b.append(' ').append(t < 0 ? "Menos " : "").append(Math.abs(t)).append(Math.abs(t) == 1 ? " grau" : " graus");
            if (!empty(sky)) b.append(", ").append(sky);
            if (!empty(city)) b.append(", em ").append(city);
            b.append('.');
        }
        return b.toString();
    }

    private static boolean empty(String s) { return s == null || s.isEmpty(); }
}
