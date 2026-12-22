package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.BountyHunter;
import java.util.List;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.MatchRules;
import java.util.UUID;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.core.TeamLeaderboard;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

final class BountyCommands {
    private static final int PAGE = 10;
    private BountyCommands() {}

    private static final PermissionCheck GAME_ADMIN = new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    static boolean isGameAdmin(CommandSourceStack source) {
        return Commands.<CommandSourceStack>hasPermission(GAME_ADMIN).test(source);
    }

    static boolean isLocalHost(MinecraftServer server, ServerPlayer player) {
        var host = server.getSingleplayerProfile();
        return player != null && !server.isDedicatedServer() && host != null && host.id().equals(player.getUUID());
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            var command = Commands.literal("bountyhunter")
                .executes(ctx -> menu(ctx.getSource()))
                .then(Commands.literal("version").executes(ctx -> ok(ctx.getSource(), BountyHunter.bootReport())))
                .then(Commands.literal("setup").executes(ctx -> setup(ctx.getSource())))
                .then(Commands.literal("ready").then(Commands.argument("revision", IntegerArgument.integer(0))
                        .executes(ctx -> ready(ctx.getSource(), IntegerArgument.getInteger(ctx,"revision")))))
                .then(Commands.literal("unready").executes(ctx -> ready(ctx.getSource(), -1)))
                .then(Commands.literal("chatmenu").executes(ctx -> chooseMenu(ctx.getSource(),true)))
                .then(Commands.literal("popupmenu").executes(ctx -> chooseMenu(ctx.getSource(),false)))
                // Vanilla checks privileged nodes before executing click events. These
                // menu-only actions check the issuer on the server in their handlers.
                .then(Commands.literal("matchui")
                    .then(Commands.literal("start").executes(ctx -> menuChange(ctx.getSource(), Stage.RUNNING)))
                    .then(Commands.literal("end").executes(ctx -> menuChange(ctx.getSource(), Stage.FINISHED)))
                    .then(Commands.literal("reset").executes(ctx -> menuChange(ctx.getSource(), Stage.WAITING))))
                .then(Commands.literal("join").executes(ctx -> join(ctx.getSource())))
                .then(Commands.literal("nickname")
                    .then(Commands.literal("open").executes(ctx -> openNickname(ctx.getSource())))
                    .then(Commands.literal("reset").executes(ctx -> nickname(ctx.getSource(), "")))
                    .then(Commands.literal("set")
                        .then(Commands.argument("name", StringArgument.greedyString())
                            .executes(ctx -> nickname(ctx.getSource(), StringArgument.getString(ctx, "name"))))))
                .then(Commands.literal("config")
                    .then(Commands.argument("action", StringArgument.word())
                        .then(Commands.argument("value", StringArgument.word())
                            .executes(ctx -> config(ctx.getSource(),StringArgument.getString(ctx,"action"),StringArgument.getString(ctx,"value"),""))
                            .then(Commands.argument("extra", StringArgument.word())
                                .executes(ctx -> config(ctx.getSource(),StringArgument.getString(ctx,"action"),StringArgument.getString(ctx,"value"),StringArgument.getString(ctx,"extra")))))))
                .then(Commands.literal("countdown").requires(Commands.hasPermission(GAME_ADMIN))
                    .then(Commands.argument("seconds", IntegerArgument.integer(3, 10))
                        .executes(ctx -> countdown(ctx.getSource(), IntegerArgument.getInteger(ctx, "seconds"), false))))
                .then(Commands.literal("give").requires(Commands.hasPermission(GAME_ADMIN))
                    .then(Commands.argument("slot", IntegerArgument.integer(1, 3))
                        .executes(ctx -> give(ctx.getSource(), IntegerArgument.getInteger(ctx, "slot") - 1)))
                    .then(Commands.literal("all").executes(ctx -> give(ctx.getSource(), -1))))
                .then(Commands.literal("gold").requires(Commands.hasPermission(GAME_ADMIN))
                    .then(Commands.argument("amount", IntegerArgument.integer(1, Integer.MAX_VALUE))
                        .executes(ctx -> gold(ctx.getSource(), IntegerArgument.getInteger(ctx, "amount")))))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("stats").executes(ctx -> statistics(ctx.getSource())))
                .then(Commands.literal("rank").executes(ctx -> rank(ctx.getSource(), 1))
                    .then(Commands.argument("page", IntegerArgument.integer(1, MatchState.MAX_PLAYERS / PAGE))
                        .executes(ctx -> rank(ctx.getSource(), IntegerArgument.getInteger(ctx, "page")))))
                .then(Commands.literal("start").requires(Commands.hasPermission(GAME_ADMIN))
                    .executes(ctx -> change(ctx.getSource(), Stage.RUNNING)))
                .then(Commands.literal("end").requires(Commands.hasPermission(GAME_ADMIN))
                    .executes(ctx -> change(ctx.getSource(), Stage.FINISHED)))
                .then(Commands.literal("reset").requires(Commands.hasPermission(GAME_ADMIN))
                    .executes(ctx -> change(ctx.getSource(), Stage.WAITING)));
            // Vanilla admin permission remains mandatory for the ordinary commands.
            // Only the host of a local world can use these mod-specific actions without cheats.
            if (environment == Commands.CommandSelection.INTEGRATED)
                command.then(Commands.literal("host")
                    .then(Commands.literal("countdown").then(Commands.argument("seconds", IntegerArgument.integer(3, 10))
                        .executes(ctx -> countdown(ctx.getSource(), IntegerArgument.getInteger(ctx, "seconds"), true))))
                    .then(Commands.literal("start").executes(ctx -> hostChange(ctx.getSource(), Stage.RUNNING)))
                    .then(Commands.literal("end").executes(ctx -> hostChange(ctx.getSource(), Stage.FINISHED)))
                    .then(Commands.literal("reset").executes(ctx -> hostChange(ctx.getSource(), Stage.WAITING))));
            dispatcher.register(command);
        });
    }

    private static int give(CommandSourceStack source, int slot) {
        if (!isGameAdmin(source)) return fail(source, "치트가 허용된 관리자만 지급 명령어를 사용할 수 있습니다.");
        var player = source.getPlayer();
        if (player == null) return fail(source, "게임 내 플레이어로 실행하세요.");
        var session = BountyServer.session(source.getServer());
        if (session == null) return unavailable(source);
        var result = BountyServer.grantBountyItems(session, player, slot);
        return switch(result) {
            case OK -> ok(source, slot == -1 ? "현재 바운티 3종을 인벤토리에 지급했습니다."
                    : "바운티 #" + (slot + 1) + " 아이템을 인벤토리에 지급했습니다.");
            case INACTIVE -> fail(source, "진행 중인 경기의 살아 있는 참가자만 지급받을 수 있습니다.");
            case NO_SPACE -> fail(source, "인벤토리 공간 부족 · 지급되지 않았습니다.");
            case INVALID_TARGET -> fail(source, "유효한 바운티 아이템이 아닙니다.");
        };
    }

    private static int gold(CommandSourceStack source, int amount) {
        if (!isGameAdmin(source)) return fail(source, "치트가 허용된 관리자만 지급 명령어를 사용할 수 있습니다.");
        var player = source.getPlayer();
        if (player == null) return fail(source, "게임 내 플레이어로 실행하세요.");
        var session = BountyServer.session(source.getServer());
        if (session == null) return unavailable(source);
        if (!BountyServer.grantTestGold(source.getServer(), player, amount))
            return fail(source, "진행 중인 경기의 살아 있는 참가자에게만 골드를 지급할 수 있습니다. 금액 한도도 확인하세요.");
        return ok(source, String.format(java.util.Locale.ROOT, "%,d G 지급 완료 · 잔액 %,d G",
                amount, session.snapshot().balance(player.getUUID())));
    }

    private static int menuChange(CommandSourceStack source, Stage goal) {
        var player = source.getPlayer();
        if (player == null || !(isGameAdmin(source) || isLocalHost(source.getServer(), player)))
            return fail(source, "방장 또는 서버 관리자만 게임을 운영할 수 있습니다.");
        return change(source, goal);
    }

    private static int hostChange(CommandSourceStack source, Stage goal) {
        if (!isLocalHost(source.getServer(), source.getPlayer()))
            return fail(source, "이 버튼은 월드를 연 플레이어만 사용할 수 있습니다.");
        return change(source, goal);
    }

    private static int chooseMenu(CommandSourceStack source,boolean chat) {
        var player=source.getPlayer();if(player==null)return 0;
        BountyServer.setChatMenu(source.getServer(),player,chat);
        return menu(source);
    }
    private static int menu(CommandSourceStack source) {
        var player = source.getPlayer();
        if (player == null) return status(source);
        if (BountyServer.session(source.getServer()) == null) return unavailable(source);
        BountyMenu.show(source.getServer(), player);
        return 1;
    }

    private static int ready(CommandSourceStack source, int revision) {
        var player = source.getPlayer();
        var server = source.getServer();
        if (!BountyServer.setReady(server, player, revision))
            return fail(source, "설정이 변경되었거나 준비할 수 없습니다. 대기방을 다시 확인하세요.");
        if (BountyServer.usesChatMenu(server, player)) BountyMenu.setup(server, player);
        return 1;
    }

    private static int setup(CommandSourceStack source) {
        var player = source.getPlayer();
        var server = source.getServer();
        var session = BountyServer.session(server);
        if (player == null || session == null) return unavailable(source);
        BountyMenu.setup(server, player);
        return 1;
    }

    private static int openNickname(CommandSourceStack source) {
        var player = source.getPlayer();
        var server = source.getServer();
        var session = BountyServer.session(server);
        if (player == null || session == null || session.snapshot().stage() != Stage.WAITING || BountyServer.countingDown(server))
            return fail(source, "게임 시작 전에만 닉네임을 설정할 수 있습니다.");
        if (!net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, BountyPackets.OpenNickname.TYPE))
            return fail(source, "클라이언트 모드를 업데이트해 주세요.");
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,
                new BountyPackets.OpenNickname(session.snapshot().matchId(), BountyServer.nickname(server, player), player.getGameProfile().name()));
        return 1;
    }

    private static int nickname(CommandSourceStack source, String name) {
        var player = source.getPlayer();
        var server = source.getServer();
        if (player == null || BountyServer.session(server) == null) return unavailable(source);
        if (!BountyServer.setNickname(server, player, name))
            return fail(source, "게임 시작 전에만 설정할 수 있습니다. 한글·영문·숫자·밑줄 1~16자.");
        BountyMenu.setup(server, player);
        return 1;
    }
    private static int config(CommandSourceStack source, String action, String value, String extra) {
        var server=source.getServer();
        var player=source.getPlayer();
        var session=BountyServer.session(server);
        if(player==null || session==null || !BountyServer.isHost(server, player))
            return fail(source,"방장 또는 서버 관리자만 설정할 수 있습니다.");
        if(session.snapshot().stage()!=Stage.WAITING || BountyServer.countingDown(server))
            return fail(source,"게임 시작 전에만 설정할 수 있습니다.");
        try {
            boolean ok;
            switch(action) {
                case "time" -> ok=BountyServer.configure(server,r->r.duration(Integer.parseInt(value)));
                case "timeedit" -> { BountyMenu.customTime(server,player); return 1; }
                case "timeadjust" -> {
                    int delta = Integer.parseInt(value);
                    if (!java.util.Set.of(-15, -5, -1, 1, 5, 15).contains(delta))
                        return fail(source, "1, 5, 15분 단위로 조정하세요.");
                    ok=BountyServer.configure(server,r->r.adjustDuration(delta));
                    if(ok) { BountyMenu.customTime(server,player); return 1; }
                }
                case "pvp" -> ok=BountyServer.configure(server,r->r.combat(Integer.parseInt(value)));
                case "resettime" -> {
                    if (!value.equals("on") && !value.equals("off")) return fail(source,"ON/OFF를 선택하세요.");
                    ok=BountyServer.configure(server,r->r.timeReset(value.equals("on")));
                }
                case "resetinventory" -> {
                    if (!value.equals("on") && !value.equals("off")) return fail(source,"ON/OFF를 선택하세요.");
                    ok=BountyServer.setInventoryReset(server,value.equals("on"));
                }
                case "mode" -> {
                    int n=Integer.parseInt(value);
                    ok=BountyServer.configure(server,r->r.mode(n));
                }
                case "reroll" -> {
                    if (session.snapshot().rules().teamCount()==0) return fail(source,"팀전을 먼저 선택하세요.");
                    int revision=BountyServer.revision(server);
                    ok=BountyServer.configure(server,r->r.randomize(BountyServer.online(server).keySet(),new java.util.Random()));
                    if(ok) {
                        BountyServer.finishTeamRoll(server,revision);
                        BountyMenu.teams(server,player);
                        BountyMenu.teamRoll(server);
                        return 1;
                    }
                }
                case "teams" -> { BountyMenu.teams(server,player); return 1; }
                case "assign" -> {
                    UUID id=UUID.fromString(value);
                    if(!BountyServer.online(server).containsKey(id) || session.snapshot().rules().teamCount()==0)
                        return fail(source,"접속 중인 팀전 플레이어를 선택하세요.");
                    ok=BountyServer.configure(server,r->r.assign(id,Integer.parseInt(extra)));
                    if(ok) { BountyMenu.teams(server,player); return 1; }
                }
                case "tiers" -> {
                    if (!session.catalog().expanded()) return fail(source, "이 월드의 이전 카탈로그는 직접 편집할 수 없습니다.");
                    if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, BountyPackets.OpenGuide.TYPE))
                        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,
                                new BountyPackets.OpenGuide(session.snapshot().matchId()));
                    else BountyMenu.tiers(server, player, Integer.parseInt(value));
                    return 1;
                }
                case "tier" -> {
                    String id="minecraft:"+value;
                    if(!session.catalog().expanded() || session.catalog().entries().stream().noneMatch(e->e.itemId().equals(id)))
                        return fail(source,"현재 승인된 출제 후보만 수정할 수 있습니다.");
                    ok=BountyServer.configure(server,r->r.tier(id,extra));
                    if(ok) {
                        var entries=session.catalog().entries().stream().sorted(java.util.Comparator.comparing(com.darkkyoung.bountyhunter.core.Catalog.Entry::itemId)).toList();
                        for(int i=0;i<entries.size();i++) if(entries.get(i).itemId().equals(id)) { BountyMenu.tiers(server,player,i/5); return 1; }
                    }
                }
                default -> { return fail(source,"알 수 없는 설정입니다."); }
            }
            if(!ok) return fail(source,"설정 값을 확인하세요.");
            BountyMenu.setup(server,player); return 1;
        } catch(IllegalArgumentException failure) { return fail(source,"설정 값을 확인하세요."); }
    }

    private static int countdown(CommandSourceStack source, int seconds, boolean host) {
        var server = source.getServer();
        var player = source.getPlayer();
        if (player != null && !BountyServer.isHost(server, player)) return fail(source, "월드 소유자만 설정할 수 있습니다.");
        if (!BountyServer.setCountdownSeconds(server, seconds)) return fail(source, "대기 상태에서 3/5/10초 중 선택하세요.");
        if (player != null) BountyMenu.setup(server, player);
        return 1;
    }

    // Backward-compatible command alias, no manual registration.
    private static int join(CommandSourceStack source) { return setup(source); }

    private static int status(CommandSourceStack source) {
        var session = BountyServer.session(source.getServer());
        if (session == null) return unavailable(source);
        var state = session.snapshot();
        String phase = switch (state.stage()) {
            case WAITING -> BountyServer.countingDown(source.getServer()) ? "시작 카운트다운" : "대기";
            case RUNNING -> "진행 중";
            case FINISHED -> "종료";
        };
        var player = source.getPlayer();
        var message = "바운티 헌터 · " + phase
                + (state.stage() == Stage.FINISHED ? " · " + outcome(state) : "");
        if (player == null) return ok(source, message);
        player.sendSystemMessage(Component.literal(message + "  ").append(menuLink()));
        return 1;
    }

    private static int rank(CommandSourceStack source, int page) {
        var session = BountyServer.session(source.getServer());
        if (session == null) return unavailable(source);
        var state = session.snapshot();
        if (state.stage() == Stage.WAITING) return fail(source, "경기가 시작되면 순위를 볼 수 있습니다.");
        if (state.rules().teamCount() > 0) {
            var board = TeamLeaderboard.of(state);
            var player = source.getPlayer();
            Integer own = player == null ? null : state.rules().teams().get(player.getUUID());
            var members = own == null ? List.<MatchState.Standing>of() : board.membersOf(own);
            int offset = (page - 1) * PAGE;
            if (page > 1 && offset >= members.size()) return fail(source, "해당 팀원 목록 페이지가 없습니다.");
            ok(source, "바운티 헌터 팀 순위");
            for (var team : board.teams()) {
                ok(source, team.rank() + "위 · " + MatchRules.teamName(team.id()) + "팀 · " + team.score() + " G"
                        + (java.util.Objects.equals(own, team.id()) ? " · 우리 팀" : ""));
            }
            if (!members.isEmpty()) {
                int pages = (members.size() + PAGE - 1) / PAGE;
                ok(source, "우리 팀원 (" + page + "/" + pages + ")");
                members.stream().skip(offset).limit(PAGE).forEach(s -> ok(source, s.name() + " · " + s.score() + " G"));
                if (page < pages) ok(source, "다음 목록: /bountyhunter rank " + (page + 1));
            }
            if (player != null) player.sendSystemMessage(menuLink());
            return 1;
        }
        var standings = state.standings();
        int offset = (page - 1) * PAGE;
        if (offset >= standings.size()) return fail(source, "해당 순위 페이지가 없습니다.");
        ok(source, "바운티 헌터 순위 (" + page + "/" + ((standings.size() + PAGE - 1) / PAGE) + ")");
        standings.stream().skip(offset).limit(PAGE).forEach(s ->
                ok(source, s.rank() + "위 · " + s.name() + " · " + s.score() + " G"));
        if (source.getPlayer() != null) source.getPlayer().sendSystemMessage(menuLink());
        return 1;
    }

    private static Component menuLink() {
        return BountyMenu.button("[메뉴]", "", ChatFormatting.GOLD, "바운티 헌터 메뉴 다시 열기");
    }

    private static int change(CommandSourceStack source, Stage goal) {
        var server = source.getServer();
        SessionBoards session = BountyServer.session(server);
        if (session == null) return unavailable(source);
        String message;
        switch (goal) {
            case RUNNING -> {
                if (source.getPlayer() != null && !BountyServer.isHost(server, source.getPlayer()))
                    return fail(source, "방장만 게임을 시작할 수 있습니다.");
                if (!BountyServer.beginCountdown(server)) return fail(source, "전원 준비 완료, 동일 모드 빌드, 생존 상태와 팀 인원 차이(최대 1명)를 확인하세요.");
                // Countdown packet has already closed and cleared chat. Do not re-open or print a menu.
                return 1;
            }
            case FINISHED -> {
                if (BountyServer.cancelCountdown(server)) {
                    message = "카운트다운 취소";
                } else {
                    if (!session.finish()) return fail(source, "진행 중인 경기가 없습니다.");
                    BountyServer.finishPresentation(server,"게임 종료");
                    if(source.getPlayer()==null) source.sendSuccess(()->Component.literal("[바운티 헌터] 게임 종료 · "+outcome(session.snapshot())),false);
                    return 1;
                }
            }
            case WAITING -> {
                if (!session.reset()) return fail(source, "종료된 경기만 새 대기실로 바꿀 수 있습니다.");
                BountyServer.useLatestCatalogAfterReset(server);
                message = "새 대기실 · /bountyhunter로 게임을 설정하세요.";
            }
            default -> throw new IllegalStateException();
        }
        BountyServer.syncAll(server);
        // Confirm through Brigadier and announce once; console is not in the player list.
        source.sendSuccess(() -> Component.literal("[바운티 헌터] " + message), false);
        var issuer = source.getPlayer();
        server.getPlayerList().getPlayers().stream().filter(p -> p != issuer)
                .forEach(p -> p.sendSystemMessage(Component.literal("[바운티 헌터] " + message + "  ").append(menuLink())));
        if (issuer != null) BountyMenu.show(server, issuer);
        return 1;
    }

    private static int statistics(CommandSourceStack source) {
        var session=BountyServer.session(source.getServer());
        if(session==null) return unavailable(source);
        var state=session.snapshot();
        if(state.stage()!=Stage.FINISHED) return fail(source,"경기 종료 후 통계를 확인할 수 있습니다.");
        var player=source.getPlayer();
        if(player!=null && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player,BountyPackets.Statistics.TYPE)) {
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,FinalResults.statistics(state));
            return 1;
        }
        return ok(source,outcome(state)+" · "+state.metrics().elapsedSeconds()+"초 · 서버 월드 bountyhunter-results 폴더");
    }

    static String outcome(MatchState state) {
        if(state.rules().teamCount()>0) {
            var teams=state.teamStandings();
            if(teams.isEmpty()) return "결과 없음";
            var winners=teams.stream().filter(t->t.score().equals(teams.getFirst().score())).map(t->MatchRules.teamName(t.team())+"팀").toList();
            return (winners.size()==1?"우승 ":"공동 1위 ")+String.join(", ",winners)+" ("+teams.getFirst().score()+" G)";
        }
        var winners = state.winners();
        if (winners.isEmpty()) return "결과 없음";
        String names = winners.stream().limit(10).map(MatchState.Standing::name).collect(Collectors.joining(", "));
        if (winners.size() > 10) names += " 외 " + (winners.size() - 10) + "명";
        return (winners.size() == 1 ? "우승 " : "공동 1위 ") + names + " (" + winners.getFirst().score() + " G)";
    }

    private static int unavailable(CommandSourceStack source) {
        return fail(source, "이 월드의 경기 데이터를 사용할 수 없습니다. 서버 로그를 확인하세요.");
    }

    private static int ok(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }
}

