package app.prisma.tv;

import android.content.Context;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

/**
 * Leitor de tela (TalkBack) para as telas desenhadas à mão: cada cartão, bloco ou linha vira um item
 * "virtual" com texto, posição na tela, estado e ação de clique. O foco do controle continua da Prisma;
 * aqui só avisamos o TalkBack quando ele muda.
 */
final class A11y extends AccessibilityNodeProvider {
    static final int BUTTON = 0, SWITCH = 1, TEXT = 2, HEADING = 3;

    /** O que a tela mostra, item por item. */
    interface Items {
        int count();
        String text(int i);
        /** Retângulo do item na View (vazio se não está visível agora). */
        void bounds(int i, Rect out);
        int kind(int i);
        boolean enabled(int i);
        boolean checked(int i);
        /** Dica falada depois do item (ou null). */
        String hint(int i);
        /** Item com o foco do controle, ou -1. */
        int focused();
        /** O leitor de tela pediu para clicar. */
        void click(int i);
        /** O leitor de tela pediu para pôr o foco aqui. */
        void focus(int i);
    }

    private final View host;
    private final Items items;
    private final AccessibilityManager am;
    private final Rect r = new Rect();
    private final int[] loc = new int[2];
    private int a11yFocused = -1;

    A11y(View host, Items items) {
        this.host = host;
        this.items = items;
        am = (AccessibilityManager) host.getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
        host.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    boolean on() { return am != null && am.isEnabled(); }

    // ---------------------------------------------------------------- avisos das Views

    /** O foco do controle foi para o item i: o TalkBack fala o item. */
    void focusChanged(int i) {
        if (!on() || i < 0 || i >= items.count()) return;
        send(i, AccessibilityEvent.TYPE_VIEW_FOCUSED);
    }

    /** A lista de itens mudou (abriu outra tela, outro painel). */
    void listChanged() {
        if (!on()) return;
        a11yFocused = -1;
        host.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    /** Fala um texto curto (título de painel, valor novo de um ajuste). */
    void say(String text) {
        if (on() && text != null && !text.isEmpty()) host.announceForAccessibility(text);
    }

    // ---------------------------------------------------------------- AccessibilityNodeProvider

    @Override
    public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
        if (id == HOST_VIEW_ID) {
            AccessibilityNodeInfo info = AccessibilityNodeInfo.obtain(host);
            host.onInitializeAccessibilityNodeInfo(info);
            for (int i = 0; i < items.count(); i++) info.addChild(host, i);
            return info;
        }
        if (id < 0 || id >= items.count()) return null;
        AccessibilityNodeInfo info = AccessibilityNodeInfo.obtain();
        int kind = items.kind(id);
        info.setSource(host, id);
        info.setParent(host);
        info.setPackageName(host.getContext().getPackageName());
        info.setClassName(className(kind));
        info.setText(items.text(id));
        String hint = items.hint(id);
        if (hint != null) info.setHintText(hint);
        info.setEnabled(items.enabled(id));

        items.bounds(id, r);
        info.setBoundsInParent(r);
        host.getLocationOnScreen(loc);
        r.offset(loc[0], loc[1]);
        info.setBoundsInScreen(r);
        info.setVisibleToUser(!r.isEmpty() && host.isShown());

        if (kind == HEADING) {
            if (Build.VERSION.SDK_INT >= 28) info.setHeading(true);
        } else {
            info.setFocusable(true);
            info.setFocused(items.focused() == id);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_FOCUS);
        }
        if ((kind == BUTTON || kind == SWITCH) && items.enabled(id)) {
            info.setClickable(true);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);
        }
        if (kind == SWITCH) {
            info.setCheckable(true);
            info.setChecked(items.checked(id));
        }
        info.setAccessibilityFocused(a11yFocused == id);
        info.addAction(a11yFocused == id ? AccessibilityNodeInfo.AccessibilityAction.ACTION_CLEAR_ACCESSIBILITY_FOCUS
                : AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS);
        return info;
    }

    @Override
    public boolean performAction(int id, int action, Bundle args) {
        if (id == HOST_VIEW_ID) return host.performAccessibilityAction(action, args);
        if (id < 0 || id >= items.count()) return false;
        switch (action) {
            case AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS:
                if (a11yFocused == id) return false;
                if (a11yFocused >= 0) send(a11yFocused, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                a11yFocused = id;
                host.invalidate();
                send(id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);
                return true;
            case AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS:
                if (a11yFocused != id) return false;
                a11yFocused = -1;
                host.invalidate();
                send(id, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED);
                return true;
            case AccessibilityNodeInfo.ACTION_FOCUS:
                if (items.kind(id) == HEADING) return false;
                items.focus(id);
                return true;
            case AccessibilityNodeInfo.ACTION_CLICK:
                int k = items.kind(id);
                if ((k != BUTTON && k != SWITCH) || !items.enabled(id)) return false;
                items.click(id);
                return true;
            default:
                return false;
        }
    }

    private void send(int i, int type) {
        if (!on()) return;
        ViewParent p = host.getParent();
        if (p == null) return;
        AccessibilityEvent e = AccessibilityEvent.obtain(type);
        e.setPackageName(host.getContext().getPackageName());
        e.setClassName(className(items.kind(i)));
        e.setSource(host, i);
        e.setEnabled(items.enabled(i));
        if (items.kind(i) == SWITCH) e.setChecked(items.checked(i));
        e.getText().add(items.text(i));
        p.requestSendAccessibilityEvent(host, e);
    }

    private static String className(int kind) {
        switch (kind) {
            case BUTTON: return "android.widget.Button";
            case SWITCH: return "android.widget.Switch";
            default: return "android.widget.TextView";
        }
    }
}
