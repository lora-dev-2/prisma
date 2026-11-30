package app.prisma.tv.core;

/**
 * Aparência aplicada na tela.
 * Não é um enum de propósito: o javac 21 grava parâmetros sem nome no valueOf() dos enums,
 * e o d8 do build-tools 34 quebra com isso (NullPointerException). Ver scripts/build.ps1.
 */
public final class Theme {
    public static final Theme LIGHT = new Theme("LIGHT");
    public static final Theme DARK = new Theme("DARK");

    public final String name;
    private Theme(String name) { this.name = name; }

    @Override public String toString() { return name; }
}
