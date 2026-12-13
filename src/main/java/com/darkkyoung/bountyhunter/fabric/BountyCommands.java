package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.BountyHunter;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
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
                .then(Commands.literal("join").executes(ctx -> join(ctx.getSource())))
                .then(Commands.literal("leave").executes(ctx -> leave(ctx.getSource())))
                .then(Commands.literal("countdown").requires(Commands.hasPermission(GAME_ADMIN))
                    .then(Commands.argument("seconds", IntegerArgument.integer(3, 10))
                        .executes(ctx -> countdown(ctx.getSource(), IntegerArgument.getInteger(ctx, "seconds"), false))))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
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

    private static int hostChange(CommandSourceStack source, Stage goal) {
        if (!isLocalHost(source.getServer(), source.getPlayer()))
            return fail(source, "이 버튼은 월드를 연 플레이어만 사용할 수 있습니다.");
        return change(source, goal);
    }

    private static int menu(CommandSourceStack source) {
        var player = source.getPlayer();
        if (player == null) return status(source);
        if (BountyServer.session(source.getServer()) == null) return unavailable(source);
        BountyMenu.show(source.getServer(), player);
        return 1;
    }

    private static int setup(CommandSourceStack source) {
        var player = source.getPlayer();
        var server = source.getServer();
        var session = BountyServer.session(server);
        if (player == null || session == null) return unavailable(source);
        // Opening settings is an explicit participation action for the local host.
        if (isLocalHost(server, player) && session.snapshot().stage() == Stage.WAITING
                && !BountyServer.countingDown(server) && BountyServer.survival(player) && BountyServer.canPlay(player))
            session.register(player.getUUID(), player.getGameProfile().name());
        BountyMenu.setup(server, player);
        return 1;
    }

    private static int leave(CommandSourceStack source) {
        var server = source.getServer();
        var session = BountyServer.session(server);
        var player = source.getPlayer();
        if (session == null || player == null) return unavailable(source);
        if (BountyServer.countingDown(server) || !session.unregister(player.getUUID()))
            return fail(source, "대기실에서만 참가를 취소할 수 있습니다.");
        BountyMenu.setup(server, player);
        return 1;
    }

    private static int countdown(CommandSourceStack source, int seconds, boolean host) {
        var server = source.getServer();
        var player = source.getPlayer();
        if (host && !isLocalHost(server, player)) return fail(source, "월드 소유자만 설정할 수 있습니다.");
        if (!BountyServer.setCountdownSeconds(server, seconds)) return fail(source, "대기 상태에서 3/5/10초 중 선택하세요.");
        if (player != null) BountyMenu.setup(server, player);
        return 1;
    }

    private static int join(CommandSourceStack source) throws CommandSyntaxException {
        var session = BountyServer.session(source.getServer());
        if (session == null) return unavailable(source);
        var player = source.getPlayerOrException();
        if (BountyServer.countingDown(source.getServer()) || session.snapshot().stage() != Stage.WAITING) return fail(source, "참가는 카운트다운 전에만 등록할 수 있습니다.");
        if (session.snapshot().participants().containsKey(player.getUUID()))
            return setup(source);
        if (!BountyServer.survival(player) || !BountyServer.canPlay(player))
            return fail(source, "호환되는 바운티 헌터 모드를 설치하고 생존 모드로 참가하세요.");
        if (!session.register(player.getUUID(), player.getGameProfile().name()))
            return fail(source, "참가자를 추가할 수 없습니다.");
        BountyMenu.setup(source.getServer(), player);
        return 1;
    }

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
        var registration = player == null ? "" : state.participants().containsKey(player.getUUID()) ? " · 참가 등록됨" : " · 미등록";
        var message = "바운티 헌터 · " + phase + " · 참가 " + state.participants().size() + "명" + registration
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
                if (!BountyServer.beginCountdown(server)) return fail(source, "대기 상태에서 모든 등록 참가자가 생존 모드로 접속해야 시작할 수 있습니다.");
                // Countdown packet has already closed and cleared chat. Do not re-open or print a menu.
                return 1;
            }
            case FINISHED -> {
                if (BountyServer.cancelCountdown(server)) {
                    message = "카운트다운 취소";
                } else {
                    if (!session.finish()) return fail(source, "진행 중인 경기가 없습니다.");
                    message = "게임 종료 · " + outcome(session.snapshot()) + " · /bountyhunter rank";
                }
            }
            case WAITING -> {
                if (!session.reset()) return fail(source, "종료된 경기만 새 대기실로 바꿀 수 있습니다.");
                BountyServer.useLatestCatalogAfterReset(server);
                message = "새 대기실 · /bountyhunter join으로 다시 등록하세요.";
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

    private static String outcome(MatchState state) {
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
