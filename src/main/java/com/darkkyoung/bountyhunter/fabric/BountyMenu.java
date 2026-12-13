package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.MatchState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

final class BountyMenu {
    private BountyMenu() {}

    static void show(MinecraftServer server, ServerPlayer player) {
        var session = BountyServer.session(server);
        if (session == null) {
            player.sendSystemMessage(Component.literal("[바운티 헌터] 이 월드의 경기 데이터를 사용할 수 없습니다.").withStyle(ChatFormatting.RED));
            return;
        }
        var state = session.snapshot();
        var operator = BountyCommands.isGameAdmin(player.createCommandSourceStack());
        var owner = BountyCommands.isLocalHost(server, player);
        if (BountyServer.countingDown(server)) {
            player.sendSystemMessage(Component.literal("◆ 바운티 헌터 · 시작 카운트다운").withStyle(ChatFormatting.GOLD));
            if (operator || owner) player.sendSystemMessage(button("[시작 취소]", operator ? "end" : "host end", ChatFormatting.YELLOW, "카운트다운을 취소합니다"));
            return;
        }
        for (var line : lines(state.stage(), state.participants().size(), state.participants().containsKey(player.getUUID()),
                BountyServer.canPlay(player), BountyServer.survival(player), operator, owner))
            player.sendSystemMessage(line);
    }

    static List<Component> lines(MatchState.Stage stage, int participants, boolean registered,
                                 boolean compatible, boolean survival, boolean operator, boolean owner) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("◆ 바운티 헌터").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        String phase = switch (stage) {
            case WAITING -> "대기";
            case RUNNING -> "진행 중";
            case FINISHED -> "종료";
        };
        lines.add(Component.literal(phase + " · 참가 " + participants + "명 · " + (registered ? "등록됨" : "미등록"))
                .withStyle(ChatFormatting.GRAY));
        String hint = switch (stage) {
            case WAITING -> !compatible ? "플레이하려면 같은 버전의 바운티 헌터 모드를 설치하세요."
                    : !survival && !registered ? "생존 모드에서 참가할 수 있어요."
                    : "현상금 아이템을 손에 들고 우클릭해 제출하세요.";
            case RUNNING -> registered ? "현상금 아이템을 손에 들고 우클릭해 제출하세요."
                    : "경기 시작 후에는 참가 등록이 닫혀요.";
            case FINISHED -> "누적 현상금 순위에서 우승 결과를 확인하세요.";
        };
        lines.add(Component.literal(hint));
        var actions = Component.empty();
        if (stage == MatchState.Stage.WAITING && !registered && compatible && survival)
            append(actions, button("[참가 등록]", "join", ChatFormatting.GREEN, "이 경기에 참가합니다"));
        if (stage != MatchState.Stage.WAITING)
            append(actions, button("[순위]", "rank", ChatFormatting.AQUA, "누적 현상금 순위"));
        if (operator || owner) {
            String prefix = operator ? "" : "host ";
            switch (stage) {
                case WAITING -> {
                    if (participants > 0)
                        append(actions, button("[경기 시작]", prefix + "start", ChatFormatting.GREEN, "등록된 참가자와 경기를 시작합니다"));
                }
                case RUNNING -> append(actions, button("[경기 종료]", prefix + "end", ChatFormatting.YELLOW, "현재 결과를 확정합니다"));
                case FINISHED -> append(actions, button("[새 대기실]", prefix + "reset", ChatFormatting.YELLOW, "종료된 경기를 새 대기 상태로 전환합니다"));
            }
        }
        append(actions, button("[상태]", "status", ChatFormatting.AQUA, "현재 경기 단계와 참가 여부"));
        lines.add(actions.append(Component.literal("  · T로 채팅 열기").withStyle(ChatFormatting.GRAY)));
        return lines;
    }

    private static void append(MutableComponent row, Component button) {
        if (!row.getSiblings().isEmpty()) row.append("  ");
        row.append(button);
    }

    static MutableComponent button(String label, String subcommand, ChatFormatting color, String detail) {
        var command = subcommand.isEmpty() ? "/bountyhunter" : "/bountyhunter " + subcommand;
        return Component.literal(label).withStyle(style -> style.withBold(true).withColor(color)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(detail))));
    }
}
