package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.fabric.BountyPackets.RankRow;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Rankings;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;

final class RankHud {
    private static final int W = HudPlacement.RANK_WIDTH;
    private static final int ROW = 13, HEADER = 16;
    private static final int GOLD = 0xFFF1CD76;
    private RankHud() {}

    static void draw(Minecraft mc, GuiGraphicsExtractor g, HudPlacement.Box box, Rankings packet, boolean preview) {
        var rows = packet.rows();
        UUID local = mc.player == null ? new UUID(0, 0) : mc.player.getUUID();
        if (rows.isEmpty() && preview) rows = List.of(new RankRow(1, local, "사냥꾼", 1250),
                new RankRow(2, new UUID(0, 1), "Ranger", 650),
                new RankRow(3, new UUID(0, 2), "Scout", 180));
        if (rows.isEmpty()) return;
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(box.x(), box.y());
            pose.scale(box.scale());
            int h = preview ? HudPlacement.RANK_HEIGHT : HEADER + rows.size() * ROW + 1;
            g.fill(0, 0, W, h, 0xEC241B19);
            g.fill(0, 0, W, 1, 0xFF95703B);
            g.fill(0, 1, W, HEADER - 1, 0xFA3B2A20);
            g.fill(0, HEADER - 1, W, HEADER, 0xFF9A7544);
            g.text(mc.font, packet.teams() ? "개인 현상금 순위" : "현상금 순위", 6, 4, GOLD, true);
            for (int i = 0; i < rows.size(); i++) {
                RankRow row = rows.get(i);
                int y = HEADER + i * ROW;
                boolean me = row.player().equals(local);
                int tint = switch (row.rank()) {
                    case 1 -> 0xFFFFD166;
                    case 2 -> 0xFFD1DEEA;
                    case 3 -> 0xFFF0AA7F;
                    default -> 0xFFE7DCCE;
                };
                g.fill(1, y, W - 1, y + ROW, me ? 0xFF4A3924 : i % 2 == 0 ? 0xFF2D2220 : 0xFF382823);
                if (me) g.fill(1, y, 3, y + ROW, GOLD);
                if (i == Rankings.TOP) g.fill(3, y, W - 3, y + 1, 0xFFA17A46);
                String ordinal = Integer.toString(row.rank());
                g.text(mc.font, marked(ordinal, row.rank()), 5, y + 3, tint, false);
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(row.player());
                var skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(row.player());
                PlayerFaceExtractor.extractRenderState(g, skin, 23, y + 2, 9);
                String score = String.format(Locale.ROOT, "%,d", row.score());
                if (mc.font.width(score) > 43) score = String.format(Locale.ROOT, "%.1e", (double) row.score());
                int scoreX = W - 6 - mc.font.width(score);
                String name = BountyHud.fit(mc.font, row.name(), scoreX - 42);
                g.text(mc.font, marked(name, row.rank()), 36, y + 3, tint, false);
                g.text(mc.font, score, scoreX, y + 3, me ? GOLD : 0xFFE9D8B9, false);
            }
        } finally {
            pose.popMatrix();
        }
    }

    private static Component marked(String text, int rank) {
        var value = Component.literal(text);
        return rank <= 3 ? value.withStyle(ChatFormatting.BOLD) : value;
    }
}
