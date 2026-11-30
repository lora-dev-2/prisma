package app.prisma.tv.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;

public class DockModelTest {
    private static List<String> list(String... s) { return Arrays.asList(s); }
    private static Set<String> set(String... s) { return new HashSet<>(Arrays.asList(s)); }

    @Test public void codificaEDecodifica() {
        DockModel d = new DockModel(list("a", "b"), set("c"));
        DockModel e = DockModel.decode(d.encode());
        assertEquals(d.visible(), e.visible());
        assertTrue(e.isHidden("c"));
    }
    @Test public void decodificaVazioOuLixo() {
        assertEquals(list(), DockModel.decode(null).visible());
        assertEquals(list(), DockModel.decode("").visible());
    }
    @Test public void moverParaDireita() {
        DockModel d = new DockModel(list("a", "b", "c"), set());
        d.moveRight("a");
        assertEquals(list("b", "a", "c"), d.visible());
    }
    @Test public void moverParaEsquerdaNoInicioNaoFazNada() {
        DockModel d = new DockModel(list("a", "b"), set());
        d.moveLeft("a");
        assertEquals(list("a", "b"), d.visible());
    }
    @Test public void pruneRemoveDesinstalados() {
        DockModel d = new DockModel(list("a", "b"), set());
        d.prune(set("b"));
        assertEquals(list("b"), d.visible());
    }
    @Test public void escondidoNaoApareceMesmoNaOrdem() {
        DockModel d = new DockModel(list("a", "b"), set("a"));
        assertEquals(list("b"), d.visible());
    }
    @Test public void addNaoDuplica() {
        DockModel d = new DockModel(list("a"), set());
        d.add("a");
        assertEquals(1, d.visible().size());
    }
    @Test public void removeTiraDaDock() {
        DockModel d = new DockModel(list("a", "b"), set());
        d.remove("a");
        assertEquals(list("b"), d.visible());
    }
    @Test public void esconderTiraDaDockEMostrarNaoVolta() {
        DockModel d = new DockModel(list("a", "b"), set());
        d.hide("a");
        assertEquals(list("b"), d.visible());
        d.unhide("a");
        assertEquals(list("b"), d.visible());
        assertTrue(!d.isHidden("a"));
    }
}
