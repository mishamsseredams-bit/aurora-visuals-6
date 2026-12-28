package com.aurora.visuals;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Visuals", "HUD", "Utilities"};
    private static final int W = 320, H = 216, CARD_W = 149, CARD_H = 20, SIDE = 132, ACCENT = 0xFF7C5CFF;
    private static int tab, scroll;
    private Module selected, dragged;
    private int dragX, dragY;
    private String status = "";
    private final long opened = System.currentTimeMillis();

    public MenuScreen() {
        super(Text.literal("Aurora"));
    }

    private int left() {
        return (width - W) / 2 - (selected == null ? 0 : SIDE / 2);
    }

    private int top() {
        return (height - H) / 2;
    }

    private List<Module> shown() {
        return Module.ALL.stream().filter(m -> m.category.equals(TABS[tab])).toList();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x50000008);
        int x = left(), y = top();
        float in = Ui.ease(opened, 260);
        c.getMatrices().push();
        c.getMatrices().translate(width / 2f, height / 2f, 0);
        c.getMatrices().scale(0.85f + 0.15f * in, 0.85f + 0.15f * in, 1);
        c.getMatrices().translate(-width / 2f, -height / 2f + (1 - in) * 18, 0);
        Hud.rounded(c, x, y, W, H, 0xF2101016);
        Ui.text(c, "✦", x + 10, y + 9, ACCENT);
        for (int i = 0; i < TABS.length; i++) {
            Ui.text(c, TABS[i], x + 30 + i * 60, y + 9, i == tab ? Hud.TEXT : Hud.DIM);
            if (i == tab) c.fill(x + 30 + i * 60, y + 20, x + 30 + i * 60 + Ui.width(TABS[i]), y + 21, ACCENT);
        }

        c.enableScissor(x, y + 26, x + W, y + H - 6);
        List<Module> list = shown();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = x + 8 + (i % 2) * (CARD_W + 6), cy = y + 28 + (i / 2) * (CARD_H + 4) - scroll;
            float hover = Ui.anim("card" + m.id, inside(mx, my, cx, cy, CARD_W, CARD_H) ? 1 : 0, 0);
            float on = Ui.anim("on" + m.id, m.enabled ? 1 : 0, m.enabled ? 1 : 0);
            Hud.rounded(c, cx, cy, CARD_W, CARD_H,
                    Ui.mix(m == selected ? 0xFF2A2640 : 0xFF1A1A23, 0xFF322C50, hover));
            Ui.text(c, m.name, cx + 7, cy + 6, m.enabled ? Hud.TEXT : Hud.DIM);
            if (!m.settings.isEmpty()) Ui.text(c, "•••", cx + CARD_W - 48, cy + 6, Hud.DIM);
            Hud.rounded(c, cx + CARD_W - 28, cy + 5, 21, 10, Ui.mix(0xFF34343F, ACCENT, on));
            Hud.rounded(c, cx + CARD_W - 27 + Math.round(11 * on), cy + 6, 8, 8, Hud.TEXT);
        }
        c.disableScissor();

        if (selected != null) {
            float open = Ui.anim("side" + selected.id, 1, 0);
            int sx = x + W + 4 - Math.round((1 - open) * 30);
            Hud.rounded(c, sx, y, SIDE, 28 + selected.settings.size() * 18, 0xF2101016);
            Ui.text(c, selected.name, sx + 8, y + 9, ACCENT);
            int sy = y + 24;
            for (Module.Setting s : selected.settings) {
                Hud.rounded(c, sx + 4, sy, SIDE - 8, 16, 0xFF1A1A23);
                Ui.text(c, s.name, sx + 8, sy + 4, Hud.DIM);
                String v = s.text();
                Ui.text(c, v, sx + SIDE - 8 - Ui.width(v), sy + 4, Hud.TEXT);
                sy += 18;
            }
        }
        Hud.rounded(c, width / 2 - 60, y + H + 4, 120, 18, ACCENT);
        Ui.center(c, "Переместить HUD", width / 2, y + H + 9, Hud.TEXT);
        Ui.center(c, "ЛКМ: вкл/выкл и +   ПКМ: настройки и −   HUD перетаскивается",
                width / 2, height - 12, Hud.DIM);
        Hud.rounded(c, x + W - 62, y + 4, 56, 16, 0xFF2A2640);
        Ui.center(c, "Конфиги", x + W - 34, y + 7, Hud.TEXT);
        Hud.rounded(c, x + W - 122, y + 4, 56, 16, 0xFF2A2640);
        Ui.center(c, "Бинды", x + W - 94, y + 7, Hud.TEXT);
        Hud.rounded(c, x, y - 20, 90, 16, 0xFF2A2640);
        Ui.center(c, "Оптимизация", x + 45, y - 17, Hud.TEXT);
        Ui.text(c, status, x + 96, y - 17, 0xFF7CFFB0);
        c.getMatrices().pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = left(), y = top();
        if (inside(mx, my, x + W - 122, y + 4, 56, 16)) {
            client.setScreen(new BindsScreen(this));
            return true;
        }
        if (inside(mx, my, x, y - 20, 90, 16)) {
            status = Optimizer.apply();
            return true;
        }
        if (inside(mx, my, x + W - 62, y + 4, 56, 16)) {
            client.setScreen(new ConfigScreen(this));
            return true;
        }
        if (inside(mx, my, width / 2 - 60, y + H + 4, 120, 18)) {
            client.setScreen(new HudEditScreen());
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, x + 28 + i * 60, y + 4, 56, 18)) {
                tab = i;
                scroll = 0;
                selected = null;
                return true;
            }
        }
        if (selected != null) {
            int sy = y + 24;
            for (Module.Setting s : selected.settings) {
                if (inside(mx, my, x + W + 8, sy, SIDE - 8, 16)) {
                    int dir = button == 0 ? 1 : -1;
                    if (s.options != null) s.cycle(dir);
                    else s.set(s.value + dir * s.step);
                    return true;
                }
                sy += 18;
            }
        }
        List<Module> list = shown();
        for (int i = 0; i < list.size() && my >= y + 26 && my < y + H - 6; i++) {
            Module m = list.get(i);
            int cx = x + 8 + (i % 2) * (CARD_W + 6), cy = y + 28 + (i / 2) * (CARD_H + 4) - scroll;
            if (!inside(mx, my, cx, cy, CARD_W, CARD_H)) continue;
            boolean dots = inside(mx, my, cx + CARD_W - 52, cy, 22, CARD_H);
            if (button == 0 && !dots) m.enabled = !m.enabled;
            else {
                selected = selected == m || m.settings.isEmpty() ? null : m;
                if (selected != null) Ui.reset("side" + selected.id);
            }
            return true;
        }
        for (Module m : Module.ALL) {
            if (m.w > 0 && m.enabled && inside(mx, my, m.x, m.y, (int) (m.w * m.scale), (int) (m.h * m.scale))) {
                dragged = m;
                dragX = (int) mx - m.x;
                dragY = (int) my - m.y;
                return true;
            }
        }
        return false;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int max = Math.max(0, (shown().size() + 1) / 2 * (CARD_H + 4) - (H - 34));
        scroll = Math.max(0, Math.min(max, scroll - (int) (vertical * 16)));
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged == null) return false;
        dragged.x = Math.max(0, Math.min(width - dragged.w, (int) mx - dragX));
        dragged.y = Math.max(0, Math.min(height - dragged.h, (int) my - dragY));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragged = null;
        return true;
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
