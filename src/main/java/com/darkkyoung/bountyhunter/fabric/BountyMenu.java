package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.MatchRules;
import com.darkkyoung.bountyhunter.core.Catalog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

final class BountyMenu {
    private BountyMenu() {}

    static void clearMenu(ServerPlayer player, boolean close) {
        if (ServerPlayNetworking.canSend(player, BountyPackets.MenuUi.TYPE))
            ServerPlayNetworking.send(player, new BountyPackets.MenuUi(close));
    }

    private static List<BountyPackets.LobbyMember> members(MinecraftServer server) {
        var rules = BountyServer.session(server).snapshot().rules();
        var host = BountyServer.host(server);
        return server.getPlayerList().getPlayers().stream().map(player -> {
            var id = player.getUUID();
            return new BountyPackets.LobbyMember(id, BountyServer.nickname(server, player),
                    rules.teams().getOrDefault(id,-1), id.equals(host), BountyServer.confirmed(server,id),
                    BountyServer.eligibleForLobby(player));
        }).sorted(java.util.Comparator.comparing(BountyPackets.LobbyMember::host).reversed()
                .thenComparing(BountyPackets.LobbyMember::name).thenComparing(BountyPackets.LobbyMember::id)).toList();
    }

    static void refresh(MinecraftServer server, boolean reopenRoom) {
        var members = members(server);
        boolean assigned = BountyServer.session(server).snapshot().rules().balanced(BountyServer.online(server).keySet());
        for (var player : server.getPlayerList().getPlayers())
            sendLobby(server, player, reopenRoom && !BountyServer.usesChatMenu(server, player)
                    ? BountyPackets.Lobby.ROOM : BountyPackets.Lobby.UPDATE, members, assigned);
    }

    private static void sendLobby(MinecraftServer server, ServerPlayer player, int page,
                                  List<BountyPackets.LobbyMember> members, boolean assigned) {
        if (!ServerPlayNetworking.canSend(player,BountyPackets.Lobby.TYPE)) return;
        var rules = BountyServer.session(server).snapshot().rules();
        boolean host = !members.isEmpty() && members.getFirst().host() && members.getFirst().id().equals(player.getUUID());
        ServerPlayNetworking.send(player, new BountyPackets.Lobby(page, host, BountyServer.nickname(server,player),
                rules.minutes(), rules.teamCount(), rules.resetTime(), BountyServer.resetsInventory(server),
                assigned, BountyServer.revision(server), BountyServer.countdownSeconds(server), rules.pvp(), members));
    }

    private static boolean popup(MinecraftServer server,ServerPlayer player,int page) {
        var session=BountyServer.session(server);
        if(session==null||BountyServer.countingDown(server)||session.snapshot().stage()!=MatchState.Stage.WAITING
                || BountyServer.usesChatMenu(server,player)||!ServerPlayNetworking.canSend(player,BountyPackets.Lobby.TYPE))return false;
        sendLobby(server, player, page, members(server), session.snapshot().rules().balanced(BountyServer.online(server).keySet()));
        return true;
    }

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
            if (operator || owner) player.sendSystemMessage(button("[시작 취소]", "matchui end", ChatFormatting.YELLOW, "카운트다운을 취소합니다"));
            return;
        }
        clearMenu(player, false);
        if (state.stage() == MatchState.Stage.WAITING) {
            if (popup(server,player,0)) return;
            player.sendSystemMessage(Component.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━"));
            player.sendSystemMessage(Component.literal("◆ 바운티 헌터").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.sendSystemMessage(Component.literal("바운티 헌터에 오신 것을 환영합니다!"));
            player.sendSystemMessage(Component.literal("현상금 아이템을 모아 손에 들고 우클릭해 제출하세요."));
            player.sendSystemMessage(Component.literal("목표: 가장 많은 현상금을 획득하세요.").withStyle(ChatFormatting.YELLOW));
            player.sendSystemMessage(button("[게임 시작]", "setup", ChatFormatting.GREEN, "모드 설정"));
            player.sendSystemMessage(Component.literal("§8/bountyhunter · 채팅 메뉴 다시 열기"));
            player.sendSystemMessage(Component.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━"));
            return;
        }
        for (var line : lines(state.stage(), state.participants().size(), state.participants().containsKey(player.getUUID()),
                BountyServer.canPlay(player), BountyServer.survival(player), operator, owner))
            player.sendSystemMessage(line);
    }

    static void setup(MinecraftServer server, ServerPlayer player) { setup(server, player, false); }

    private static void setup(MinecraftServer server, ServerPlayer player, boolean custom) {
        var session = BountyServer.session(server);
        if (session == null || session.snapshot().stage() != MatchState.Stage.WAITING || BountyServer.countingDown(server)) {
            show(server, player);
            return;
        }
        if (popup(server,player,2)) return;
        clearMenu(player, false);
        var rules=session.snapshot().rules();
        player.sendSystemMessage(Component.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━"));
        player.sendSystemMessage(Component.literal("§6§l[ 바운티 헌터 · 모드 설정 ]"));
        player.sendSystemMessage(Component.literal("접속 중인 모든 플레이어가 함께 시작합니다."));
        var nickname = Component.literal("내 닉네임: " + BountyServer.nickname(server, player) + " ");
        append(nickname, button("[설정]", "nickname open", ChatFormatting.AQUA, "닉네임 입력 창 열기"));
        append(nickname, button("[기본값]", "nickname reset", ChatFormatting.GRAY, "원래 Minecraft 이름으로 복원"));
        player.sendSystemMessage(nickname);
        if (BountyServer.resetsInventory(server))
            player.sendSystemMessage(Component.literal("주의: 시작 시 모든 참가자의 소지품이 삭제됩니다.").withStyle(ChatFormatting.RED));
        boolean confirmed = BountyServer.confirmed(server, player.getUUID());
        player.sendSystemMessage(button(confirmed ? "[준비 취소]" : "[준비 완료]",
                confirmed ? "unready" : "ready " + BountyServer.revision(server), ChatFormatting.YELLOW, "내 준비 상태 변경"));
        if (BountyServer.isHost(server,player)) {
            player.sendSystemMessage(button("[티어 표 수정]","config tiers 0",ChatFormatting.AQUA,"출제 후보의 티어 변경"));
            player.sendSystemMessage(Component.literal("제한 시간: "+(rules.minutes()==0?"무제한":rules.minutes()+"분")));
            var times=Component.empty();
            for(int m:new int[]{0,15,30,60,90,120}) append(times,button("["+(m==0?"무제한":m+"분")+"]","config time "+m,rules.minutes()==m?ChatFormatting.GREEN:ChatFormatting.GRAY,"전체 게임 제한 시간"));
            append(times, button("[커스텀]", "config timeedit 0", ChatFormatting.AQUA, "분 단위로 제한 시간 직접 조정"));
            player.sendSystemMessage(times);
            if (custom) showInlineTime(player, rules.minutes());
            var modes=Component.empty();
            for(int n:new int[]{0,2,3,4}) append(modes,button(n==0?"[개인전]":"[팀전 "+n+"팀]","config mode "+n,rules.teamCount()==n?ChatFormatting.GREEN:ChatFormatting.GRAY,"게임 방식 선택"));
            player.sendSystemMessage(modes);
            if(rules.teamCount()>0) player.sendSystemMessage(button("[팀 배정]","config teams 0",ChatFormatting.AQUA,"랜덤 재배정 또는 수동 배정"));
            var reset=Component.literal("인게임 시간 초기화 ");
            append(reset,button("[ON]","config resettime on",rules.resetTime()?ChatFormatting.GREEN:ChatFormatting.GRAY,"시작할 때 아침으로 초기화"));
            append(reset,button("[OFF]","config resettime off",!rules.resetTime()?ChatFormatting.GREEN:ChatFormatting.GRAY,"현재 월드 시간 유지"));
            player.sendSystemMessage(reset);
            var inventoryReset = Component.literal("인벤토리 초기화 ");
            append(inventoryReset, button("[ON]", "config resetinventory on", BountyServer.resetsInventory(server)?ChatFormatting.GREEN:ChatFormatting.GRAY,
                    "주의: 게임 시작 시 모든 참가자의 소지품·방어구·보조 손 삭제"));
            append(inventoryReset, button("[OFF]", "config resetinventory off", !BountyServer.resetsInventory(server)?ChatFormatting.GREEN:ChatFormatting.GRAY,
                    "기존 소지품 유지 (기본값)"));
            player.sendSystemMessage(inventoryReset);
            var combat=Component.literal("PvP ");
            for(int n=0;n<=2;n++) append(combat,button("["+MatchRules.combatName(n)+"]","config pvp "+n,
                    rules.pvp()==n?ChatFormatting.GREEN:ChatFormatting.GRAY,"경기 참가자 간 직접 피해 정책"));
            player.sendSystemMessage(combat);
            player.sendSystemMessage(button("[게임 시작]","matchui start",ChatFormatting.GREEN,"접속 중인 모든 플레이어와 시작"));
        } else {
            player.sendSystemMessage(Component.literal("제한 시간: "+(rules.minutes()==0?"무제한":rules.minutes()+"분")+" · "+(rules.teamCount()==0?"개인전":"팀전 "+rules.teamCount()+"팀")));
            player.sendSystemMessage(Component.literal("§7방장 또는 서버 관리자가 게임을 설정하고 시작합니다."));
        }
        player.sendSystemMessage(button("[뒤로]","",ChatFormatting.GRAY,"환영 메뉴로 돌아가기"));
        player.sendSystemMessage(Component.literal("§8━━━━━━━━━━━━━━━━━━━━━━━━━━"));
    }

    static void teamRoll(MinecraftServer server) {
        var rules=BountyServer.session(server).snapshot().rules();
        for(var player:server.getPlayerList().getPlayers()) {
            Integer team=rules.teams().get(player.getUUID());
            if(team!=null && team>=0 && team<rules.teamCount() && ServerPlayNetworking.canSend(player,BountyPackets.TeamRoll.TYPE))
                ServerPlayNetworking.send(player,new BountyPackets.TeamRoll(rules.teamCount(),team,BountyServer.revision(server)));
        }
    }

    static void teams(MinecraftServer server,ServerPlayer player) {
        var session=BountyServer.session(server);
        if(session==null || session.snapshot().rules().teamCount()==0) { setup(server,player); return; }
        if (popup(server,player,3)) return;
        clearMenu(player,false);
        var rules=session.snapshot().rules();
        player.sendSystemMessage(Component.literal("§6§l[ 팀 배정 ]"));
        player.sendSystemMessage(button("[랜덤 배정 / 다시 섞기]","config reroll 0",ChatFormatting.GREEN,"원하는 팀이 나올 때까지 반복 가능"));
        player.sendSystemMessage(Component.literal("수동 배정: 이름 옆 팀 버튼 선택"));
        for(var p:BountyServer.online(server).entrySet().stream().sorted(java.util.Map.Entry.comparingByValue()).toList()) {
            var line=Component.literal(p.getValue()+" ");
            for(int t=0;t<rules.teamCount();t++) append(line,button("["+MatchRules.teamName(t)+"]","config assign "+p.getKey()+" "+t,java.util.Objects.equals(rules.teams().get(p.getKey()),t)?ChatFormatting.GREEN:ChatFormatting.GRAY,"이 팀으로 이동"));
            player.sendSystemMessage(line);
        }
        player.sendSystemMessage(Component.literal(rules.balanced(BountyServer.online(server).keySet())?"§a팀 배정 완료":"§e모든 접속자를 배정하고 팀 인원 차이를 1명 이하로 맞추세요."));
        player.sendSystemMessage(button("[배정 완료 / 설정으로]","setup",ChatFormatting.GREEN,"현재 팀 유지"));
    }

    static void tiers(MinecraftServer server,ServerPlayer player,int requested) {
        var session=BountyServer.session(server);
        if(session==null || !session.catalog().expanded()) { setup(server,player); return; }
        clearMenu(player,false);
        var entries=session.catalog().entries().stream().sorted(java.util.Comparator.comparing(Catalog.Entry::itemId)).toList();
        int pages=(entries.size()+4)/5, page=Math.max(0,Math.min(pages-1,requested));
        player.sendSystemMessage(Component.literal("§6§l[ 티어 표 수정 ] §7"+(page+1)+"/"+pages));
        for(var e:entries.subList(page*5,Math.min(entries.size(),page*5+5))) {
            String id=e.itemId().substring(10);
            var line=Component.literal(id+" · "+e.tier()+" ");
            for(String t:new String[]{"F","E","D","C","B","A","default"}) append(line,button(t.equals("default")?"[기본]":"["+t+"]","config tier "+id+" "+t,e.tier().equals(t)?ChatFormatting.GREEN:ChatFormatting.GRAY,"티어 및 보상 변경"));
            player.sendSystemMessage(line);
        }
        var nav=Component.empty();
        if(page>0) append(nav,button("[이전]","config tiers "+(page-1),ChatFormatting.AQUA,"이전 페이지"));
        if(page+1<pages) append(nav,button("[다음]","config tiers "+(page+1),ChatFormatting.AQUA,"다음 페이지"));
        append(nav,button("[설정으로]","setup",ChatFormatting.GREEN,"변경 유지"));
        player.sendSystemMessage(nav);
        player.sendSystemMessage(Component.literal("§7직접 수정: /bountyhunter config tier 아이템ID A~F"));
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
        lines.add(Component.literal(phase)
                .withStyle(ChatFormatting.GRAY));
        String hint = switch (stage) {
            case WAITING -> !compatible ? "플레이하려면 같은 버전의 바운티 헌터 모드를 설치하세요."
                    : !survival && !registered ? "생존 모드에서 참가할 수 있어요."
                    : "현상금 아이템을 손에 들고 우클릭해 제출하세요.";
            case RUNNING -> registered ? "현상금 아이템을 손에 들고 우클릭해 제출하세요."
                    : "게임 시작 후 접속한 플레이어는 다음 게임부터 참여할 수 있어요.";
            case FINISHED -> "통계 보기에서 최종 경기 결과를 확인하세요.";
        };
        lines.add(Component.literal(hint));
        var actions = Component.empty();
        if (stage != MatchState.Stage.WAITING)
            append(actions, button("[순위]", "rank", ChatFormatting.AQUA, "누적 현상금 순위"));
        if (stage == MatchState.Stage.FINISHED)
            append(actions,button("[통계 보기]","stats",ChatFormatting.GOLD,"최종 순위 및 개인 경기 통계"));
        if (operator || owner) {
            switch (stage) {
                case WAITING -> {
                    if (participants > 0)
                        append(actions, button("[게임 시작]", "matchui start", ChatFormatting.GREEN, "접속 중인 모든 플레이어와 게임을 시작합니다"));
                }
                case RUNNING -> append(actions, button("[게임 종료]", "matchui end", ChatFormatting.YELLOW, "현재 결과를 확정합니다"));
                case FINISHED -> append(actions, button("[새 대기실]", "matchui reset", ChatFormatting.YELLOW, "종료된 경기를 새 대기 상태로 전환합니다"));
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

    static void customTime(MinecraftServer server, ServerPlayer player) { setup(server, player, true); }

    private static void showInlineTime(ServerPlayer player, int minutes) {
        var row = Component.empty();
        append(row, button("[-]", "config timeadjust -1", ChatFormatting.AQUA, "1분 감소"));
        append(row, Component.literal(minutes == 0 ? "무제한" : minutes + "분").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        append(row, button("[+]", "config timeadjust 1", ChatFormatting.AQUA, "1분 증가"));
        append(row, button("[-5]", "config timeadjust -5", ChatFormatting.GRAY, "5분 감소"));
        append(row, button("[+5]", "config timeadjust 5", ChatFormatting.GRAY, "5분 증가"));
        append(row, directTimeInput());
        append(row, button("[완료]", "setup", ChatFormatting.GREEN, "조절 접기"));
        player.sendSystemMessage(row);
    }

    private static MutableComponent directTimeInput() {
        return Component.literal("[직접 입력]").withStyle(style -> style.withBold(true).withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent.SuggestCommand("/bountyhunter config time "))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("1~1440분을 입력한 뒤 Enter. 예: 45"))));
    }

    static MutableComponent button(String label, String subcommand, ChatFormatting color, String detail) {
        var command = subcommand.isEmpty() ? "/bountyhunter" : "/bountyhunter " + subcommand;
        return Component.literal(label).withStyle(style -> style.withBold(true).withColor(color)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(detail))));
    }
}
