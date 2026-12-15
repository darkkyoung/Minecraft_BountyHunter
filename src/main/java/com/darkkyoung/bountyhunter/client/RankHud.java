package com.darkkyoung.bountyhunter.client;

import com.darkkyoung.bountyhunter.core.MatchRules;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.RankRow;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Rankings;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.TeamRankings;
import java.math.BigInteger;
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
    private static final int TEAM_ROW = 11, MEMBER_ROW = 12, SECTION = 14, FOOTER = 11;
    private static final int GOLD = 0xFFF1CD76;
    private record RankText(Component ordinal, Component name, String score, int scoreX) {}
    private static final HudCache<RankRow, RankText> RANK_TEXT = new HudCache<>(16);
    private static final HudCache<BigInteger, String> SCORE_TEXT = new HudCache<>(24);
    static void clearPresentation() { RANK_TEXT.clear(); SCORE_TEXT.clear(); }
    private RankHud() {}

    private static RankText rankText(Minecraft mc, RankRow row) {
        return RANK_TEXT.get(row, () -> {
            String score = String.format(Locale.ROOT, "%,d", row.score());
            if (mc.font.width(score) > 43) score = String.format(Locale.ROOT, "%.1e", (double) row.score());
            int scoreX = W - 20 - mc.font.width(score);
            int nameWidth = scoreX - 36 - 10;
            String name = BountyHud.fit(mc.font, row.name(), nameWidth);
            while (nameWidth > 0 && mc.font.width(marked(name, row.rank())) > scoreX - 36 - 10)
                name = BountyHud.fit(mc.font, row.name(), --nameWidth);
            return new RankText(marked(Integer.toString(row.rank()), row.rank()), marked(name, row.rank()), score, scoreX);
        });
    }

    static int height(TeamRankings teams) {
        return teams == null ? HudPlacement.RANK_HEIGHT : HEADER + teams.teams().size() * TEAM_ROW + SECTION
                + teams.members().size() * MEMBER_ROW + (teams.hidden() > 0 ? FOOTER : 0) + 1;
    }

    static void draw(Minecraft mc, GuiGraphicsExtractor g, HudPlacement.Box box, Rankings packet, TeamRankings teams, boolean preview) {
        if (teams != null) {
            drawTeam(mc, g, box, teams);
            return;
        }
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
            g.text(mc.font, packet.teams() ? "개인 획득 기여" : "보유 골드 순위", 6, 4, GOLD, true);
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
                var text = rankText(mc, row);
                g.text(mc.font, text.ordinal(), 5, y + 3, tint, false);
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(row.player());
                var skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(row.player());
                PlayerFaceExtractor.extractRenderState(g, skin, 23, y + 2, 9);
                g.text(mc.font, text.name(), 36, y + 3, tint, false);
                g.text(mc.font, text.score(), text.scoreX(), y + 3, me ? GOLD : 0xFFE9D8B9, false);
                coin(g, W - 14, y + 3);
            }
        } finally {
            pose.popMatrix();
        }
    }

    private static void drawTeam(Minecraft mc, GuiGraphicsExtractor g, HudPlacement.Box box, TeamRankings packet) {
        UUID local = mc.player == null ? new UUID(0, 0) : mc.player.getUUID();
        var own = packet.teams().stream().filter(team -> team.id() == packet.ownTeam()).findFirst().orElseThrow();
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(box.x(), box.y());
            pose.scale(box.scale());
            int accent = teamColor(own.id());
            g.fill(0, 0, W, height(packet), 0xEC241B19);
            g.fill(0, 0, W, 1, accent);
            g.fill(0, 1, W, HEADER - 1, 0xFA3B2A20);
            g.fill(0, HEADER - 1, W, HEADER, 0xFF9A7544);
            g.text(mc.font, "팀 현상금 순위", 6, 4, GOLD, true);
            String badge = "우리 팀 " + (packet.teams().stream().filter(row -> row.rank() == own.rank()).count() > 1 ? "공동 " : "")
                    + own.rank() + "위";
            g.text(mc.font, badge, W - 6 - mc.font.width(badge), 4, accent, false);

            int y = HEADER;
            for (var row : packet.teams()) {
                boolean ours = row.id() == own.id();
                int color = teamColor(row.id());
                g.fill(1, y, W - 1, y + TEAM_ROW, ours ? 0xFF4A3924 : 0xFF2D2220);
                if (ours) g.fill(1, y, 3, y + TEAM_ROW, color);
                g.text(mc.font, marked(row.rank() + "위", ours ? 1 : 4), 6, y + 2, color, false);
                g.text(mc.font, MatchRules.teamName(row.id()) + "팀", 29, y + 2, color, false);
                String score = scoreText(mc, row.score(), "");
                g.text(mc.font, score, W - 20 - mc.font.width(score), y + 2, ours ? accent : 0xFFE9D8B9, false);
                coin(g, W - 14, y + 2);
                y += TEAM_ROW;
            }

            g.fill(0, y, W, y + SECTION, 0xFA3B2A20);
            g.fill(1, y, W - 1, y + 1, 0xFF9A7544);
            g.text(mc.font, "우리 팀원 · 획득 기여", 6, y + 4, GOLD, false);
            y += SECTION;
            for (int i = 0; i < packet.members().size(); i++) {
                var member = packet.members().get(i);
                boolean me = member.player().equals(local);
                g.fill(1, y, W - 1, y + MEMBER_ROW, me ? 0xFF4A3924 : i % 2 == 0 ? 0xFF2D2220 : 0xFF382823);
                if (me) g.fill(1, y, 3, y + MEMBER_ROW, accent);
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(member.player());
                var skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(member.player());
                PlayerFaceExtractor.extractRenderState(g, skin, 6, y + 1, 9);
                String score = scoreText(mc, BigInteger.valueOf(member.score()), "");
                int scoreX = W - 20 - mc.font.width(score);
                g.text(mc.font, BountyHud.fit(mc.font, member.name(), scoreX - 19 - 10),
                        19, y + 2, me ? accent : 0xFFE7DCCE, false);
                g.text(mc.font, score, scoreX, y + 2, me ? accent : 0xFFE9D8B9, false);
                coin(g, W - 14, y + 2);
                y += MEMBER_ROW;
            }
            if (packet.hidden() > 0)
                g.text(mc.font, BountyHud.fit(mc.font, "+" + packet.hidden() + "명 · /bountyhunter rank", W - 12),
                        6, y + 2, 0xFFDBBC94, false);
        } finally {
            pose.popMatrix();
        }
    }

    private static void coin(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x+2,y,x+6,y+8,0xFF86501A);
        g.fill(x+1,y+1,x+7,y+7,0xFF86501A);
        g.fill(x,y+2,x+8,y+6,0xFF86501A);
        g.fill(x+2,y+1,x+6,y+7,0xFFFFC54B);
        g.fill(x+1,y+2,x+7,y+6,0xFFFFC54B);
        g.fill(x+2,y+2,x+5,y+3,0xFFFFF1A4);
        g.fill(x+2,y+3,x+3,y+5,0xFFFFE786);
        g.fill(x+5,y+3,x+6,y+6,0xFFD88C24);
        g.fill(x+3,y+5,x+6,y+6,0xFFD88C24);
    }
    private static String scoreText(Minecraft mc, BigInteger value, String suffix) {
        // All callers use an empty suffix; cache numeric formatting across render frames.
        return SCORE_TEXT.get(value, () -> {
            String exact = String.format(Locale.ROOT, "%,d", value);
            return mc.font.width(exact) <= 56 ? exact : String.format(Locale.ROOT, "%.1e", value.doubleValue());
        }) + suffix;
    }

    private static int teamColor(int team) {
        return switch (team) {
            case 0 -> 0xFFFFA190;
            case 1 -> 0xFF9DC8FF;
            case 2 -> 0xFFADE2AA;
            case 3 -> 0xFFFFE29B;
            default -> GOLD;
        };
    }

    private static Component marked(String text, int rank) {
        var value = Component.literal(text);
        return rank <= 3 ? value.withStyle(ChatFormatting.BOLD) : value;
    }
}
