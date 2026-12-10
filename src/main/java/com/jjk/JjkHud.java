package com.jjk;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class JjkHud {
    private JjkHud() {}

    private static final int PANEL_W = 132;
    private static final int ROW_H = 20;

    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Technique t = ClientState.technique;
        if (mc.player == null || mc.options.hudHidden || t == null) return;

        TextRenderer tr = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int rows = t.abilities.length;

        int x = sw - PANEL_W - 6;
        int y = sh / 2 - (rows * ROW_H + 34) / 2;

        // Заголовок
        String name = t.title.split(" — ")[0];
        String sub = t.title.contains(" — ") ? t.title.split(" — ")[1] : "";
        panel(ctx, x - 2, y - 2, PANEL_W + 4, 26, 0x99000000);
        ctx.drawTextWithShadow(tr, name, x + 3, y + 1, 0xFFE0A030);
        ctx.drawTextWithShadow(tr, tr.trimToWidth(sub, PANEL_W - 6), x + 3, y + 12, 0xFFAAAAAA);

        // Шкала проклятой энергии
        int by = y + 28;
        float frac = Math.max(0f, Math.min(1f, ClientState.energy / Jjk.MAX_ENERGY));
        ctx.fill(x, by, x + PANEL_W, by + 11, 0xCC000000);
        ctx.fill(x + 1, by + 1, x + PANEL_W - 1, by + 10, 0xFF101830);
        int fw = (int) ((PANEL_W - 2) * frac);
        ctx.fill(x + 1, by + 1, x + 1 + fw, by + 6, 0xFF4FB4FF);
        ctx.fill(x + 1, by + 6, x + 1 + fw, by + 10, 0xFF2563C9);
        ctx.drawCenteredTextWithShadow(tr, "ПЭ " + (int) ClientState.energy + "/" + (int) Jjk.MAX_ENERGY,
            x + PANEL_W / 2, by + 2, 0xFFFFFFFF);

        // Способности
        for (int i = 0; i < rows; i++) {
            Ability a = t.abilities[i];
            int ry = by + 15 + i * ROW_H;
            int cd = i < ClientState.cooldowns.length ? ClientState.cooldowns[i] : 0;
            boolean noEnergy = ClientState.energy < a.cost;

            ctx.fill(x, ry, x + PANEL_W, ry + ROW_H - 2, 0x99000000);
            if (cd > 0) {
                int cw = (int) (PANEL_W * Math.min(1f, cd / (float) Math.max(1, a.cooldown)));
                ctx.fill(x, ry, x + cw, ry + ROW_H - 2, 0xAA606060);
            }

            // Кнопка
            String key = JjkClient.KEYS[i].getBoundKeyLocalizedText().getString();
            ctx.fill(x + 2, ry + 2, x + 18, ry + ROW_H - 4, 0xFF2B2B2B);
            ctx.drawCenteredTextWithShadow(tr, key, x + 10, ry + 5, 0xFFFFFF55);

            // Название
            int color = cd > 0 ? 0xFFAAAAAA : (noEnergy ? 0xFFFF7777 : 0xFFFFFFFF);
            ctx.drawTextWithShadow(tr, tr.trimToWidth(a.title, PANEL_W - 52), x + 22, ry + 5, color);

            // Справа: перезарядка или стоимость
            String right = cd > 0 ? String.format("%.1f", cd / 20.0) : String.valueOf((int) a.cost);
            int rc = cd > 0 ? 0xFFFFFFFF : 0xFF66B8FF;
            ctx.drawTextWithShadow(tr, right, x + PANEL_W - 4 - tr.getWidth(right), ry + 5, rc);
        }
    }

    private static void panel(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + h, color);
    }
}
