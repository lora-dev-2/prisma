package app.prisma.tv.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Apps da dock (em ordem) e apps escondidos. Nomes de pacote nunca têm ',' nem '|',
 * então a forma salva é "a,b,c|x,y" (dock | escondidos).
 */
public final class DockModel {
    private final List<String> order = new ArrayList<>();
    private final Set<String> hidden = new LinkedHashSet<>();

    public DockModel(List<String> order, Set<String> hidden) {
        for (String p : order) add(p);
        this.hidden.addAll(hidden);
    }

    /** Apps que aparecem na dock, na ordem. */
    public List<String> visible() {
        List<String> v = new ArrayList<>();
        for (String p : order) if (!hidden.contains(p)) v.add(p);
        return Collections.unmodifiableList(v);
    }

    public boolean contains(String pkg) { return order.contains(pkg); }
    public boolean isHidden(String pkg) { return hidden.contains(pkg); }

    public void add(String pkg) { if (pkg != null && !pkg.isEmpty() && !order.contains(pkg)) order.add(pkg); }
    public void remove(String pkg) { order.remove(pkg); }

    public void moveLeft(String pkg) { move(pkg, -1); }
    public void moveRight(String pkg) { move(pkg, +1); }

    private void move(String pkg, int delta) {
        List<String> v = visible();
        int i = v.indexOf(pkg), j = i + delta;
        if (i < 0 || j < 0 || j >= v.size()) return;
        Collections.swap(order, order.indexOf(pkg), order.indexOf(v.get(j)));
    }

    /** Esconde: some da dock e da lista de escolha. */
    public void hide(String pkg) { hidden.add(pkg); order.remove(pkg); }
    /** Deixa de esconder; não volta sozinho para a dock. */
    public void unhide(String pkg) { hidden.remove(pkg); }

    /** Tira da dock e dos escondidos o que não está mais instalado. */
    public void prune(Set<String> installed) {
        order.retainAll(installed);
        hidden.retainAll(installed);
    }

    public String encode() { return String.join(",", order) + "|" + String.join(",", hidden); }

    public static DockModel decode(String s) {
        List<String> o = new ArrayList<>();
        Set<String> h = new LinkedHashSet<>();
        if (s != null) {
            String[] parts = s.split("\\|", -1);
            for (String p : parts[0].split(",")) if (!p.trim().isEmpty()) o.add(p.trim());
            if (parts.length > 1) for (String p : parts[1].split(",")) if (!p.trim().isEmpty()) h.add(p.trim());
        }
        return new DockModel(o, h);
    }
}
