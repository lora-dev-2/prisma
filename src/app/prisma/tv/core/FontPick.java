package app.prisma.tv.core;

/** Escolhe entre a Inter (embutida) e a fonte personalizada que o usuário copiou para o aparelho. */
public final class FontPick {
    static final long MIN = 10 * 1024, MAX = 20L * 1024 * 1024;

    private FontPick() {}

    /** @return "CUSTOM" só se o modo pede e o arquivo existe com tamanho plausível; senão "INTER". */
    public static String choose(String mode, boolean fileExists, long fileSize) {
        if (!"CUSTOM".equals(mode) || !fileExists) return "INTER";
        return fileSize >= MIN && fileSize <= MAX ? "CUSTOM" : "INTER";
    }

    /**
     * Depois de carregar: no Android 8–9, um arquivo corrompido não dá erro e vira a fonte padrão do
     * sistema (Typeface.DEFAULT). Nesse caso a Prisma volta para a Inter.
     */
    public static String afterLoad(boolean loadedIsSystemDefault) {
        return loadedIsSystemDefault ? "INTER" : "CUSTOM";
    }
}
