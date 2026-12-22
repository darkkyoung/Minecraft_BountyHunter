package com.darkkyoung.bountyhunter;

import com.darkkyoung.bountyhunter.client.BountyClient;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import java.math.BigInteger;
import com.darkkyoung.bountyhunter.client.GuideClientProbe;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import com.darkkyoung.bountyhunter.fabric.BountyServer;
import com.darkkyoung.bountyhunter.fabric.MatchProbeGameTest;
import com.darkkyoung.bountyhunter.fabric.BountyPackets;
import com.darkkyoung.bountyhunter.mixin.ToastManagerAccess;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.impl.client.gametest.context.TestDedicatedServerContextImpl;
import net.fabricmc.fabric.impl.client.gametest.util.DedicatedServerImplUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import java.awt.image.BufferedImage;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class ClientBootGameTest implements FabricClientGameTest {
    private static boolean available(ClientPacketListener connection, String subcommand) {
        var result = connection.commandSuggestions().parse("bountyhunter " + subcommand, connection.getSuggestionsProvider()).parseResults();
        return !result.getReader().canRead() && result.getContext().getCommand() != null;
    }

    @Override public void runTest(ClientGameTestContext context) {
        // Fabric fires game-message callbacks on the client thread. Inspect the
        // actual received components, including their Vanilla click bindings.
        List<Component> chat = new ArrayList<>();
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) chat.add(message);
        });
        var properties = new Properties();
        properties.setProperty("server-ip", "127.0.0.1");
        properties.setProperty("gamemode", "survival");
        properties.setProperty("level-name", "phase3-bounty-verification");
        GameProfile profile;
        BountyPackets.Snapshot initial;
        BountyPackets.Snapshot completed;
        int heldAfter;
        try (var server = context.worldBuilder().createServer(properties)) {
            try (var connection = server.connect()) {
                connection.waitForChunksRender();
                context.waitFor(client -> client.player != null && available(client.player.connection, "join"), 200);
                profile = context.computeOnClient(client -> client.player.getGameProfile());
                context.waitForScreen(com.darkkyoung.bountyhunter.client.LobbyScreen.class);
                capture(context, "bountyhunter-lobby-join-with-vanilla-notices");
                // Capture the artwork separately after native connection toasts. Never clear these in the mod.
                context.runOnClient(client -> client.gui.toastManager().clear());
                context.waitTicks(4);
                capture(context, "bountyhunter-lobby-welcome");
                context.clickScreenButton("시작하기");
                capture(context, "bountyhunter-lobby-instructions");
                context.clickScreenButton("개인 설정");
                capture(context, "bountyhunter-guest-settings");
                context.clickScreenButton("UI 편집");
                context.clickScreenButton("취소");
                context.clickScreenButton("대기방");
                capture(context, "bountyhunter-guest-roster");
                context.waitForScreen(com.darkkyoung.bountyhunter.client.LobbyScreen.class);
                context.runOnClient(client -> {
                    check(client.gui.screen().children().stream().noneMatch(w->w instanceof net.minecraft.client.gui.components.Button button
                            && button.getMessage().getString().equals("게임 시작")), "Non-admin got start button");
                    client.player.connection.sendCommand("bountyhunter chatmenu");
                    client.gui.setScreen(null);
                });
                context.waitFor(client -> action(chat, "/bountyhunter setup") != null, 120);
                context.getInput().pressKey(options -> options.keyChat);
                context.waitForScreen(ChatScreen.class);
                context.takeScreenshot("bountyhunter-welcome-chat");
                context.runOnClient(client -> {
                    var connectionCommands = client.player.connection;
                    check(available(connectionCommands, "version"), "Version command unavailable");
                    check(!available(connectionCommands, "start") && !available(connectionCommands, "end")
                            && !available(connectionCommands, "reset"), "Admin commands leaked to non-OP");
                    check(!available(connectionCommands,"give 1") && !available(connectionCommands,"give all")
                            && !available(connectionCommands,"gold 1000"),"Test grant commands leaked to non-OP");
                    check(BountyClient.snapshot() == null, "No HUD before start");
                    check(chat.stream().anyMatch(line -> line.getString().equals("◆ 바운티 헌터")), "Welcome title missing");
                    check(action(chat, "/bountyhunter matchui start") == null,
                            "Non-admin received a start button");
                    client.player.connection.sendCommand("bountyhunter version");
                    MenuClick.perform(action(chat, "/bountyhunter setup"), client);
                    client.player.connection.sendCommand("bountyhunter matchui start");
                    client.gui.setScreen(null);
                });
                context.waitFor(client -> chat.stream().anyMatch(line -> line.getString().contains("방장 또는 서버 관리자만 게임을 운영")), 100);
                server.runOnServer(s -> check(MatchProbeGameTest.snapshot(s).participants().isEmpty(), "Setup must not register players before start"));
                GuideClientProbe.verify(context);
                addBossBar(server, "primary", "red");
                addBossBar(server, "secondary", "purple");
                context.waitTicks(5);
                var vanilla = capture(context, "bountyhunter-vanilla-boss-bars");
                int vanillaFirst = stripe(vanilla, 0xEC3500, 96, false).y();
                int vanillaSecond = stripe(vanilla, 0x7B00EC, 96, false).y();
                double guiScale = context.computeOnClient(client -> client.getWindow().getGuiScale());
                check(Math.abs(vanillaFirst / guiScale - 13) <= 2 && vanillaSecond > vanillaFirst,
                        "Inactive game moved or reordered vanilla boss bars");
                String name = context.computeOnClient(client -> client.player.getGameProfile().name());
                server.runCommand("op " + name);
                context.waitFor(client -> available(client.player.connection, "start"), 100);
                context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter matchui start"));
                context.waitFor(client -> chat.stream().anyMatch(line -> line.getString().contains("전원 준비 완료")), 100);
                server.runOnServer(s -> check(MatchProbeGameTest.snapshot(s).participants().isEmpty(), "Unready lobby started"));
                server.runOnServer(MatchProbeGameTest::readyPlayer);
                context.getInput().pressKey(options -> options.keyChat);
                context.waitForScreen(ChatScreen.class);
                context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter setup"));
                context.waitFor(client -> action(chat, "/bountyhunter matchui start") != null, 100);
                context.runOnClient(client -> {
                    MenuClick.perform(action(chat, "/bountyhunter matchui start"), client);
                    check(!(client.gui.screen() instanceof net.minecraft.client.gui.screens.ConfirmScreen),
                            "The OP's own game start button still opens vanilla permission confirmation");
                });
                context.waitFor(client -> client.gui.screen() == null && client.gameMode.getPlayerMode() == GameType.ADVENTURE, 60);
                server.runOnServer(s -> {
                    check(MatchProbeGameTest.snapshot(s).stage() == Stage.WAITING, "Countdown must not start the board immediately");
                    check(MatchProbeGameTest.snapshot(s).participants().size() == s.getPlayerList().getPlayers().size(), "Every online player must be included automatically");
                    check(s.getPlayerList().getPlayers().getFirst().gameMode.getGameModeForPlayer() == GameType.ADVENTURE, "Countdown must use Adventure");
                });
                context.waitFor(client -> client.gui.screen() == null && client.gameMode.getPlayerMode() == GameType.ADVENTURE, 60);
                context.waitTicks(20);
                check(context.computeOnClient(client -> BountyClient.snapshot() == null), "Board appeared before countdown completed");
                context.takeScreenshot("bountyhunter-five-second-countdown");
                context.waitFor(client -> BountyClient.snapshot() != null, 240);
                context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL && client.gui.screen() == null, 60);
                initial = context.computeOnClient(client -> BountyClient.snapshot());
                check(initial.slots().size() == 3 && initial.score() == 0 && initial.slots().stream().allMatch(v -> v.quantity()==1), "Initial single-item HUD state");
                context.waitFor(client -> BountyClient.rankings().rows().size() == 1
                        && BountyClient.rankings().rows().getFirst().player().equals(client.player.getUUID()), 100);
                context.waitTicks(10);
                context.runOnClient(client -> client.gui.toastManager().clear());
                context.waitTicks(3);
                assertBoardAboveBars(context, "bountyhunter-centered-boss-bars", vanillaFirst, vanillaSecond);
                server.runCommand("recipe give @a minecraft:oak_planks");
                context.waitFor(client -> client.gui.toastManager().getToast(RecipeToast.class, Toast.NO_TOKEN) != null
                        && !((ToastManagerAccess) client.gui.toastManager()).bountyhunter$occupiedSlots().isEmpty(), 100);
                context.waitTicks(15);
                // Keep exact sprite-color sampling independent of the translucent
                // chat history in this small test viewport.
                context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
                var withRecipe = assertBoardAboveBars(context, "bountyhunter-recipe-and-boss-bars", vanillaFirst, vanillaSecond);
                check(stripe(withRecipe, 0xDEDEDE, 68, true).y() < 40 * guiScale,
                        "Recipe toast is missing at the top right while the board is shown");
                context.runOnClient(client -> client.gui.toastManager().clear());
                context.waitTicks(4);
                assertBoardAboveBars(context, "bountyhunter-after-recipe", vanillaFirst, vanillaSecond);
                server.runCommand("bossbar remove bountyhunter:primary");
                server.runCommand("bossbar remove bountyhunter:secondary");

                // Pick a non-target projectile for this random catalog.
                var projectile = List.of(Items.SNOWBALL, Items.EGG, Items.EXPERIENCE_BOTTLE, Items.SPLASH_POTION).stream()
                        .filter(it -> initial.indexOf(BuiltInRegistries.ITEM.getKey(it).toString()) < 0).findFirst().orElseThrow();
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    player.setGameMode(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(projectile, 3));
                });
                context.waitFor(client -> client.player != null
                        && client.player.getMainHandItem().is(projectile)
                        && client.player.getMainHandItem().getCount() == 3, 100);
                context.getInput().pressKey(options -> options.keyUse);
                context.waitFor(client -> client.player != null && client.player.getMainHandItem().getCount() == 2, 100);
                // The client predicts consumption before the dedicated server handles the packet.
                server.waitFor(s -> s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == 2, 100);
                check(context.computeOnClient(client -> BountyClient.snapshot().equals(initial)), "Non-target changed bounty state");

                var assigned = initial.slots().getFirst();
                var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(assigned.itemId()));
                int held = Math.min(new ItemStack(item).getMaxStackSize(), assigned.quantity() + 2);
                heldAfter = held - assigned.quantity();
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                        .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, held)));
                context.waitFor(client -> client.player != null && client.player.getMainHandItem().is(item)
                        && client.player.getMainHandItem().getCount() == held, 100);
                context.getInput().holdKeyFor(options -> options.keyUse, 2);
                context.waitFor(client -> BountyClient.snapshot().score() == assigned.reward()
                        && client.player.getMainHandItem().getCount() == heldAfter, 100);
                GuideClientProbe.verifyAcceptance(context, assigned.itemId());
                context.waitFor(client -> !BountyClient.rankings().rows().isEmpty()
                        && BountyClient.rankings().rows().getFirst().score() == assigned.reward(), 100);
                completed = context.computeOnClient(client -> BountyClient.snapshot());
                check(completed.submittedSlot() == 0 && completed.slots().getFirst().generation() == assigned.generation() + 1,
                        "Actual use key did not replace the submitted slot");
                check(completed.slots().subList(1, 3).equals(initial.slots().subList(1, 3)), "Other slots were changed");
                server.runOnServer(s -> check(s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == heldAfter,
                        "Exact submission count on dedicated server"));
                context.runOnClient(client -> client.gui.toastManager().clear());
                context.takeScreenshot("bountyhunter-submission-confirmed");
                GuideClientProbe.waitForFlight(context);
                context.takeScreenshot("bountyhunter-submission-paper-flight");
                GuideClientProbe.waitForAcceptanceDone(context);
                assertHudRendered(context, "bountyhunter-phase2-submission");

                // 854x480 caps the effective GUI scale at two; resize the actual window first.
                context.runOnClient(client -> client.getWindow().setWindowed(1280, 800));
                context.waitFor(client -> client.getWindow().getWidth() >= 1200
                        && client.getWindow().getHeight() >= 720, 100);
                context.runOnClient(client -> client.options.guiScale().set(3));
                context.waitFor(client -> client.getWindow().getGuiScale() == 3, 100);
                context.waitTicks(3);
                assertHudRendered(context, "bountyhunter-phase2-gui-scale-3");
                server.runCommand("scoreboard objectives add bh_hud_test dummy");
                server.runCommand("scoreboard players set test-score bh_hud_test 1");
                server.runCommand("scoreboard objectives setdisplay sidebar bh_hud_test");
                context.waitFor(client -> client.level.getScoreboard()
                        .getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR) != null, 100);
                context.waitTicks(3);
                assertHudRendered(context, "bountyhunter-centered-sidebar");
            }
            context.waitFor(client -> BountyClient.snapshot() == null, 100);
            try (var connection = server.connect()) {
                connection.waitForChunksRender();
                context.waitFor(client -> BountyClient.snapshot() != null, 200);
                context.runOnClient(client -> {
                    var board = BountyClient.snapshot();
                    check(board.slots().equals(completed.slots()) && board.score() == completed.score()
                            && board.submittedSlot() == -1, "Rejoin did not restore the same board and score");
                    ClientPlayNetworking.send(new BountyPackets.Submit(initial.matchId(), 0,
                            initial.slots().getFirst().generation(), false));
                });
                context.waitTicks(10);
                check(context.computeOnClient(client -> BountyClient.snapshot().score() == completed.score()),
                        "Stale submission paid after rejoin");
            }
            // Deliberately omit /save-all here: normal stop must write progress itself.
        }

        Path matchFile = Path.of(properties.getProperty("level-name"), BountyServer.MATCH_FILE);
        check(Files.isRegularFile(matchFile), "Normal shutdown did not save the match");
        // The Fabric world builder deletes the named world on every createServer call.
        // Start the same dedicated server in this isolated test process without recreating the world.
        try (var server = reopen(context, properties);
             var connection = server.connect()) {
            connection.waitForChunksRender();
            context.waitFor(client -> BountyClient.snapshot() != null, 200);
            context.runOnClient(client -> {
                var restored = BountyClient.snapshot();
                check(restored.matchId().equals(completed.matchId()) && restored.slots().equals(completed.slots())
                        && restored.score() == completed.score(), "Normal server restart did not restore the same board");
                check(client.player.getMainHandItem().getCount() == heldAfter, "Vanilla inventory was not saved on stop");
                client.player.connection.sendCommand("bountyhunter rank");
            });

            server.runCommand("bountyhunter end");
            context.waitFor(client -> BountyClient.snapshot() == null, 100);
            server.runOnServer(s -> {
                var ended = MatchProbeGameTest.snapshot(s);
                check(ended.stage() == Stage.FINISHED && ended.winners().size() == 1
                        && ended.winners().getFirst().score() == completed.score(), "Wrong winner after restart");
            });
            var endedSlot = completed.slots().getFirst();
            var endedItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(endedSlot.itemId()));
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(endedItem, endedSlot.quantity())));
            context.waitFor(client -> client.player.getMainHandItem().is(endedItem)
                    && client.player.getMainHandItem().getCount() == endedSlot.quantity(), 100);
            context.runOnClient(client -> ClientPlayNetworking.send(
                    new BountyPackets.Submit(initial.matchId(), 0, endedSlot.generation(), false)));
            context.waitTicks(8);
            server.runOnServer(s -> {
                check(MatchProbeGameTest.snapshot(s).winners().getFirst().score() == completed.score(), "Late packet modified result");
                check(s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == endedSlot.quantity(),
                        "Ended match consumed inventory");
            });

            server.runCommand("bountyhunter reset");
            server.runOnServer(s -> check(MatchProbeGameTest.snapshot(s).stage() == Stage.WAITING
                    && MatchProbeGameTest.snapshot(s).participants().isEmpty(), "Reset did not isolate the next lobby"));
            context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter setup"));
            server.runOnServer(MatchProbeGameTest::readyPlayer);
            server.runCommand("bountyhunter start");
            context.waitFor(client -> BountyClient.snapshot() != null, 240);
            var next = context.computeOnClient(client -> BountyClient.snapshot());
            check(!next.matchId().equals(initial.matchId()) && next.score() == 0 && next.slots().stream().allMatch(v -> v.quantity()==1), "New match leaked previous score or ID");
            var nextSlot = next.slots().getFirst();
            var nextItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(nextSlot.itemId()));
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(nextItem, nextSlot.quantity())));
            context.waitFor(client -> client.player.getMainHandItem().is(nextItem)
                    && client.player.getMainHandItem().getCount() == nextSlot.quantity(), 100);
            context.runOnClient(client -> ClientPlayNetworking.send(
                    new BountyPackets.Submit(initial.matchId(), 0, nextSlot.generation(), false)));
            context.waitTicks(8);
            server.runOnServer(s -> check(MatchProbeGameTest.snapshot(s).standings().getFirst().score() == 0
                    && s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == nextSlot.quantity(),
                    "Prior match ID paid in the new match"));
            server.runCommand("bountyhunter end");
            context.waitFor(client -> BountyClient.snapshot() == null, 100);
        }

        // Verify FINISHED state survives a save separately from the running-state test.
        try (var server = reopen(context, properties)) {
            server.runOnServer(s -> {
                var state = MatchProbeGameTest.snapshot(s);
                check(state.stage() == Stage.FINISHED && state.winners().size() == 1
                        && state.matchId() != null && !state.matchId().equals(initial.matchId()),
                        "Finished match was not restored");
            });
        }

        byte[] damaged = {0, 13, 26, 39};
        try {
            Files.write(matchFile, damaged);
            try (var server = reopen(context, properties)) {
                server.runOnServer(s -> check(MatchProbeGameTest.snapshot(s) == null,
                        "Corrupt data should disable Bounty Hunter in this world"));
                server.runCommand("save-all flush");
            }
            check(Arrays.equals(damaged, Files.readAllBytes(matchFile)), "Corrupt match file was overwritten");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        testTeamHud(context, profile, chat);
        testLocalHost(context, chat);
    }

    private static void testTeamHud(ClientGameTestContext context, GameProfile profile, List<Component> chat) {
        var properties = new Properties();
        properties.setProperty("server-ip", "127.0.0.1");
        properties.setProperty("gamemode", "survival");
        properties.setProperty("level-name", "team-hud-verification");
        properties.setProperty("level-type", "minecraft:flat");
        try (var server = context.worldBuilder().createServer(properties)) {
            var path = Path.of(properties.getProperty("level-name"), BountyServer.MATCH_FILE);
            server.runOnServer(s -> MatchProbeGameTest.seedTeamMatch(path, profile.id(), profile.name()));
        }
        try (var server = reopen(context, properties); var connection = server.connect()) {
            connection.waitForChunksRender();
            context.waitFor(client -> BountyClient.snapshot() != null && BountyClient.teamRankings() != null, 200);
            context.runOnClient(client -> {
                var board = BountyClient.teamRankings();
                check(board.ownTeam() == 0 && board.teams().stream().map(t -> t.id()).toList().equals(List.of(1, 0, 2)),
                        "Team totals did not arrive in score order");
                check(board.teams().get(1).rank() == 2 && board.teams().get(1).score().equals(BigInteger.valueOf(600)),
                        "Local team rank or sum is wrong");
                check(board.members().stream().map(BountyPackets.RankRow::name).toList().equals(List.of("RedScout", profile.name()))
                                && board.members().stream().map(BountyPackets.RankRow::score).toList().equals(List.of(450L, 150L)),
                        "Team roster must show only our members with individual scores");
                check(BountyClient.rankings().rows().isEmpty(), "Team HUD received a legacy personal scoreboard");
                client.gui.hud.getChat().clearMessages(false);
            });
            var shot = capture(context, "bountyhunter-team-rankings");
            check(stripe(shot, 0xFFA190, 55, false).from() < shot.getWidth() / 4,
                    "Highlighted team leaderboard did not render on the left");
            context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter rank"));
            context.waitFor(client -> chat.stream().anyMatch(line -> line.getString().contains("RedScout · 450 G")), 100);

            var snapshot = context.computeOnClient(client -> BountyClient.snapshot());
            var assigned = snapshot.slots().getFirst();
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(assigned.itemId()));
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                    .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, assigned.quantity())));
            context.waitFor(client -> client.player.getMainHandItem().is(item)
                    && client.player.getMainHandItem().getCount() == assigned.quantity(), 100);
            check(item == Items.SPRUCE_BOAT, "Expected a real spruce boat target");
            context.getInput().pressKey(options -> options.keyUse);
            context.waitFor(client -> client.player.getMainHandItem().isEmpty(), 100);
            context.waitFor(client -> {
                var board = BountyClient.teamRankings();
                return board != null && board.teams().getFirst().id() == 0
                        && board.teams().getFirst().score().equals(BigInteger.valueOf(600 + assigned.reward()))
                        && board.members().stream().anyMatch(row -> row.player().equals(profile.id())
                                && row.score() == 150 + assigned.reward());
            }, 100);
            int earned = 600 + (int) assigned.reward();
            context.waitFor(client -> BountyClient.wallet() != null && BountyClient.wallet().shared()
                    && BountyClient.wallet().gold().equals(Integer.toString(earned)), 100);
            server.runCommand("execute at " + profile.name() + " run setblock ~2 ~ ~ minecraft:cobblestone");
            context.runOnClient(client -> {
                client.gui.toastManager().clear();
                client.gui.hud.getChat().clearMessages(false);
            });
            GuideClientProbe.openShop(context);
            GuideClientProbe.selectShopSlot(context, 1);
            context.getInput().setCursorPos(2, 2);
            context.waitTicks(3);
            capture(context, "bountyhunter-frontier-shop");
            context.clickScreenButton("50 G");
            context.waitTicks(2);
            check(context.computeOnClient(client -> BountyClient.wallet().gold().equals(Integer.toString(earned))),
                    "Choosing a product must not spend gold before confirmation");
            context.clickScreenButton("200 G");
            context.clickScreenButton("200 G 확인");
            context.waitFor(client -> BountyClient.wallet().gold().equals(Integer.toString(earned - 200)), 100);
            GuideClientProbe.waitForCompass(context);
            context.runOnClient(client -> {
                client.gui.toastManager().clear();
                client.gui.hud.getChat().clearMessages(false);
                client.player.setXRot(0);
            });
            context.waitTicks(5);
            GuideClientProbe.waitForAcceptanceDone(context);
            context.waitTicks(2);
            assertCompassRender(capture(context, "bountyhunter-tracking-compass"));

            // Add the extra 100 G required by the escalated second compass.
            server.runOnServer(s -> MatchProbeGameTest.credit(s, 100));
            context.waitFor(client -> BountyClient.wallet().gold().equals(Integer.toString(earned - 100))
                    && BountyClient.wallet().trackPrice() == 300, 100);
            GuideClientProbe.openShopDirect(context);
            GuideClientProbe.selectShopSlot(context, 2);
            context.clickScreenButton("300 G");
            context.clickScreenButton("300 G 확인");
            GuideClientProbe.waitForReceipt(context, "꽝 · 1,000 블록 범위 내 없음");
            check(chat.stream().noneMatch(line -> line.getString().contains("꽝 ·")), "Purchase leaked into chat");
            context.waitFor(client -> BountyClient.wallet().gold().equals(Integer.toString(earned - 400))
                    && BountyClient.wallet().trackPrice() == 400, 100);
            GuideClientProbe.waitForReceipt(context, "−300 G");
            var previous = context.computeOnClient(client -> BountyClient.snapshot().slots());
            context.runOnClient(client -> {
                var wallet = BountyClient.wallet();
                var request = new BountyPackets.PurchaseRequest(wallet.match(), wallet.token(),
                        BountyPackets.PurchaseRequest.REFRESH, 1, previous.get(1).generation());
                ClientPlayNetworking.send(request);
                ClientPlayNetworking.send(request);
            });
            GuideClientProbe.waitForReceipt(context, "교체 완료");
            context.waitFor(client -> BountyClient.wallet().gold().equals(Integer.toString(earned - 450))
                    && BountyClient.wallet().refreshPrice() == 150
                    && BountyClient.snapshot().slots().get(0).equals(previous.get(0))
                    && BountyClient.snapshot().slots().get(2).equals(previous.get(2))
                    && !BountyClient.snapshot().slots().get(1).itemId().equals(previous.get(1).itemId()), 100);
            GuideClientProbe.verifyRefresh(context, previous.get(1).itemId());
            capture(context, "bountyhunter-refresh-receipt");
            var origin = context.computeOnClient(client -> client.player.position());
            GuideClientProbe.openShopDirect(context);
            context.clickScreenButton("100 G");
            context.clickScreenButton("100 G 확인");
            GuideClientProbe.waitForReceipt(context, "이동 완료");
            context.waitFor(client -> BountyClient.wallet().gold().equals(Integer.toString(earned - 550))
                    && BountyClient.wallet().eyePrice() == 200
                    && client.player.position().distanceTo(origin) > 14
                    && client.player.position().distanceTo(origin) <= 2001, 150);
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                check(player.level().noCollision(player, player.getBoundingBox()), "Eye landed inside a block");
            });
            context.waitFor(client -> BountyClient.teamRankings().teams().stream()
                    .anyMatch(t -> t.id() == 0 && t.rank() == 3 && t.score().intValue() == earned - 550), 100);
            GuideClientProbe.openShopDirect(context);
            GuideClientProbe.verifyLuckyOffer(context);
            context.clickScreenButton("10 G");
            context.clickScreenButton("10 G 확인");
            GuideClientProbe.waitForLucky(context);
            context.waitFor(client -> BountyClient.wallet().gold().equals(Integer.toString(earned-560)),100);
            capture(context,"bountyhunter-lucky-result");
            context.clickScreenButton("상점으로");
            context.getInput().pressKey(InputConstants.KEY_N);
            context.waitFor(client -> client.gui.screen()==null,100);
            server.runCommand("op " + profile.name());
            context.waitFor(client -> available(client.player.connection,"give 1")
                    && available(client.player.connection,"give 2") && available(client.player.connection,"give 3")
                    && available(client.player.connection,"give all") && available(client.player.connection,"gold 1000"),100);
            var preGrant=context.computeOnClient(client->BountyClient.snapshot());
            server.runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                for(int i=0;i<36;i++)p.getInventory().setItem(i,ItemStack.EMPTY);
                p.containerMenu.broadcastChanges();
            });
            context.waitFor(client->java.util.stream.IntStream.range(0,36)
                    .allMatch(i->client.player.getInventory().getItem(i).isEmpty()),100);
            context.runOnClient(client->{
                for(int slot=1;slot<=3;slot++)client.player.connection.sendCommand("bountyhunter give "+slot);
                client.player.connection.sendCommand("bountyhunter give all");
            });
            context.waitFor(client->preGrant.slots().stream().allMatch(target->java.util.stream.IntStream.range(0,36)
                    .map(i->{var stack=client.player.getInventory().getItem(i);
                        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(target.itemId())?stack.getCount():0;})
                    .sum()==2*target.quantity()),100);
            context.runOnClient(client->client.player.connection.sendCommand("bountyhunter gold 1000"));
            context.waitFor(client->BountyClient.wallet().gold().equals(Integer.toString(earned-560+1000))
                    && BountyClient.snapshot().score()==preGrant.score()+1000
                    && BountyClient.snapshot().slots().equals(preGrant.slots())
                    && BountyClient.teamRankings().teams().stream().anyMatch(t->t.id()==0
                            && t.score().equals(BigInteger.valueOf(earned-560+1000))),100);
            // Negative/zero amounts and out-of-range slot are not valid commands.
            context.runOnClient(client->{
                check(!available(client.player.connection,"gold 0") && !available(client.player.connection,"gold -1")
                        && !available(client.player.connection,"give 4"),"Invalid test grants registered");
            });
            server.runCommand("deop " + profile.name());
            context.waitFor(client->!available(client.player.connection,"give all")
                    && !available(client.player.connection,"gold 1000"),100);
            context.runOnClient(client->{
                client.player.connection.sendCommand("bountyhunter gold 1000");
                client.player.connection.sendCommand("bountyhunter give all");
            });
            context.waitTicks(10);
            server.runOnServer(s->{
                var state=MatchProbeGameTest.snapshot(s);
                check(state.balance(profile.id()).equals(BigInteger.valueOf(earned-560+1000)),"Non-OP credited wallet");
                for(var target:preGrant.slots()){
                    int count=java.util.stream.IntStream.range(0,36).map(i->{
                        var stack=s.getPlayerList().getPlayers().getFirst().getInventory().getItem(i);
                        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(target.itemId())?stack.getCount():0;
                    }).sum();
                    check(count==2*target.quantity(),"Non-OP got items");
                }
            });
            server.runCommand("bountyhunter end");
            context.waitFor(client -> BountyClient.snapshot() == null && BountyClient.teamRankings() == null, 100);
        }
    }

    private static void testLocalHost(ClientGameTestContext context, List<Component> chat) {
        context.runOnClient(client -> chat.clear());
        try (var world = context.worldBuilder().adjustSettings(settings -> settings.setAllowCommands(false)).create()) {
            world.getConnection().waitForChunksRender();
            context.waitForScreen(com.darkkyoung.bountyhunter.client.LobbyScreen.class);
            context.clickScreenButton("시작하기");
            context.clickScreenButton("모드 설정");
            context.waitFor(client -> client.gui.screen() instanceof com.darkkyoung.bountyhunter.client.LobbyScreen
                    && client.gui.screen().children().stream().anyMatch(w->w instanceof net.minecraft.client.gui.components.Button b
                            && b.getMessage().getString().equals("닉네임 수정")),100);
            capture(context,"bountyhunter-lobby-settings");
            context.clickScreenButton("팀전 2팀");
            context.waitFor(client -> client.gui.screen()!=null && client.gui.screen().children().stream()
                    .anyMatch(w->w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("팀 배정")),100);
            context.clickScreenButton("팀 배정");
            context.waitFor(client -> client.gui.screen()!=null && client.gui.screen().children().stream()
                    .anyMatch(w->w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("랜덤 재배정")),100);
            context.clickScreenButton("랜덤 재배정");
            context.waitForScreen(com.darkkyoung.bountyhunter.client.TeamRouletteScreen.class);
            capture(context,"bountyhunter-team-roulette");
            context.waitForScreen(com.darkkyoung.bountyhunter.client.LobbyScreen.class);
            context.clickScreenButton("설정으로");
            context.clickScreenButton("개인전");
            context.waitTicks(10);

            context.clickScreenButton("닉네임 수정");
            context.waitForScreen(com.darkkyoung.bountyhunter.client.NicknameScreen.class);
            context.runOnClient(client -> {
                var field = client.gui.screen().children().stream()
                        .filter(w -> w instanceof net.minecraft.client.gui.components.EditBox).findFirst().orElseThrow();
                ((net.minecraft.client.gui.components.EditBox)field).setValue("현상금사냥꾼");
            });
            capture(context, "bountyhunter-nickname-dialog");
            context.clickScreenButton("저장");
            context.waitForScreen(com.darkkyoung.bountyhunter.client.LobbyScreen.class);
            context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter config resetinventory on"));
            context.waitTicks(5);
            context.runOnClient(client -> {
                var field = (net.minecraft.client.gui.components.EditBox)client.gui.screen().children().stream()
                    .filter(net.minecraft.client.gui.components.EditBox.class::isInstance).findFirst().orElseThrow();
                field.setValue("37");
            });
            context.clickScreenButton("적용");
            context.waitTicks(5);
            context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter config timeadjust 5"));
            context.waitTicks(5);
            context.clickScreenButton("티어 표 수정");
            GuideClientProbe.verifyTierSave(context);
            context.waitForScreen(com.darkkyoung.bountyhunter.client.LobbyScreen.class);
            context.runOnClient(client -> check(!available(client.player.connection, "start"), "Cheats should still be disabled"));
            context.clickScreenButton("대기방");
            check(!context.computeOnClient(client -> startEnabled(client.gui.screen())), "Start enabled before confirmation");
            context.clickScreenButton("준비 완료");
            context.waitFor(client -> startEnabled(client.gui.screen()), 60);
            context.clickScreenButton("모드 설정");
            context.clickScreenButton("15분");
            context.waitTicks(8);
            context.clickScreenButton("대기방");
            check(!context.computeOnClient(client -> startEnabled(client.gui.screen())), "Rule change retained readiness");
            context.clickScreenButton("준비 완료");
            context.waitFor(client -> startEnabled(client.gui.screen()), 60);
            context.clickScreenButton("준비 취소");
            context.waitFor(client -> !startEnabled(client.gui.screen()), 60);
            context.clickScreenButton("준비 완료");
            context.waitFor(client -> startEnabled(client.gui.screen()), 60);
            capture(context, "bountyhunter-ready-room");
            context.clickScreenButton("게임 시작");
            context.waitFor(client -> client.gui.screen() == null && client.gameMode.getPlayerMode() == GameType.ADVENTURE, 60);
            context.waitFor(client -> BountyClient.snapshot() != null && client.gameMode.getPlayerMode() == GameType.SURVIVAL, 160);
            context.waitFor(client -> BountyClient.rankings().rows().stream().anyMatch(row -> row.name().equals("현상금사냥꾼")), 100);
            context.runOnClient(client->check(!available(client.player.connection,"give all")
                    && !available(client.player.connection,"gold 1000"),"No-cheats local host got grant commands"));

            context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter"));
            context.waitFor(client -> action(chat, "/bountyhunter matchui end") != null, 120);
            context.runOnClient(client -> MenuClick.perform(action(chat, "/bountyhunter matchui end"), client));
            context.waitFor(client -> action(chat, "/bountyhunter matchui reset") != null, 120);
            context.runOnClient(client -> {
                check(action(chat, "/bountyhunter rank") != null, "Rank button missing after finishing");
                check(action(chat, "/bountyhunter stats") != null, "Statistics button missing after finishing");
                MenuClick.perform(action(chat, "/bountyhunter stats"), client);
            });
            context.waitForScreen(com.darkkyoung.bountyhunter.client.StatisticsScreen.class);
            context.runOnClient(client -> {
                var report=(com.darkkyoung.bountyhunter.client.StatisticsScreen)client.gui.screen();
                check(!report.data().rows().isEmpty(),"Final statistics missing participant");
                check(report.layoutFits() && !report.personalPage(),"Statistics ranking layout");
            });
            capture(context,"bountyhunter-statistics-ranking");
            context.clickScreenButton("내 기록");
            context.runOnClient(client -> {
                var report=(com.darkkyoung.bountyhunter.client.StatisticsScreen)client.gui.screen();
                check(report.layoutFits() && report.personalPage(),"Statistics personal layout");
            });
            capture(context,"bountyhunter-statistics-personal");
            context.clickScreenButton("최종 순위");
            context.runOnClient(client -> {
                check(!((com.darkkyoung.bountyhunter.client.StatisticsScreen)client.gui.screen()).personalPage(),"Statistics rank tab did not reopen");
                client.gui.setScreen(null);
                MenuClick.perform(action(chat, "/bountyhunter matchui reset"), client);
                chat.clear();
                client.player.connection.sendCommand("bountyhunter");
            });
            context.waitFor(client -> client.gui.screen() instanceof com.darkkyoung.bountyhunter.client.LobbyScreen && BountyClient.snapshot() == null, 120);
        }
    }

    private static boolean startEnabled(net.minecraft.client.gui.screens.Screen screen) {
        return screen != null && screen.children().stream().anyMatch(w ->
                w instanceof net.minecraft.client.gui.components.Button b && b.active && b.getMessage().getString().equals("게임 시작"));
    }

    private static ClickEvent.RunCommand action(List<Component> messages, String command) {
        for (var message : messages) {
            var found = message.visitUnbounded((style, text) -> {
                if (style.getClickEvent() instanceof ClickEvent.RunCommand click && click.command().equals(command))
                    return java.util.Optional.of(click);
                return java.util.Optional.<ClickEvent.RunCommand>empty();
            }, net.minecraft.network.chat.Style.EMPTY);
            if (found.isPresent()) return found.get();
        }
        return null;
    }

    private static final class MenuClick extends Screen {
        private MenuClick() { super(Component.empty()); }
        static void perform(ClickEvent.RunCommand action, Minecraft client) {
            check(action != null, "Missing click handler");
            defaultHandleGameClickEvent(action, client, null);
        }
    }

    private static TestDedicatedServerContextImpl reopen(ClientGameTestContext context, Properties properties) {
        return new TestDedicatedServerContextImpl(context, DedicatedServerImplUtil.start(context, properties));
    }

    private static void addBossBar(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server,
                                   String id, String color) {
        String path = "bountyhunter:" + id;
        server.runCommand("bossbar add " + path + " \"" + id + " boss\"");
        server.runCommand("bossbar set " + path + " color " + color);
        server.runCommand("bossbar set " + path + " value 100");
        server.runCommand("bossbar set " + path + " players @a");
    }

    private record Stripe(int from, int to, int y) {}

    private static BufferedImage capture(ClientGameTestContext context, String name) {
        try {
            return ImageIO.read(context.takeScreenshot(name).toFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void assertCompassRender(BufferedImage image) {
        int matching = 0;
        for (int y = image.getHeight() / 2 + 4; y < image.getHeight() * 3 / 4; y++) {
            for (int x = image.getWidth() * 43 / 100; x < image.getWidth() * 57 / 100; x++) {
                int color = image.getRGB(x, y);
                int red = (color >> 16) & 255, green = (color >> 8) & 255, blue = color & 255;
                if (red > 120 && red > green * 2 && red > blue * 2) matching++;
            }
        }
        check(matching > 16, "The compass's red needle was not actually rendered below the crosshair");
    }

    private static Stripe stripe(BufferedImage image, int color, int minimum, boolean rightHalf) {
        int start = rightHalf ? image.getWidth() / 2 : 0;
        int width = image.getWidth();
        for (int y = 0; y < 2 * image.getHeight() / 3; y++) {
            for (int x = start; x < width; x++) {
                if ((image.getRGB(x, y) & 0xFFFFFF) != color) continue;
                int from = x;
                while (x + 1 < width && (image.getRGB(x + 1, y) & 0xFFFFFF) == color) x++;
                if (x - from + 1 >= minimum) return new Stripe(from, x, y);
            }
        }
        throw new AssertionError("Missing GUI stripe rgb=" + Integer.toHexString(color));
    }

    private static Stripe assertCentered(BufferedImage image) {
        var frame = stripe(image, 0xA07A44, 150, false);
        check(Math.abs(frame.from() + frame.to() + 1 - image.getWidth()) <= 4, "HUD border is not centered");
        int bodyColor = image.getRGB(frame.from() + 18, frame.y() + 4) & 0xFFFFFF;
        check(bodyColor == 0x38271D, "HUD is missing its opaque title background");
        // Check the title independently of the shared panel.
        int minX = image.getWidth(), maxX = -1, firstY = -1;
        for (int y = frame.y() + 1; y < frame.y() + 20; y++) {
            int row = 0;
            for (int x = image.getWidth() / 5; x < image.getWidth() * 4 / 5; x++)
                if (titleRgb(image, x, y)) row++;
            if (firstY < 0 && row >= 5) firstY = y;
            if (firstY < 0) continue;
            if (y > firstY + 16) break;
            for (int x = image.getWidth() / 5; x < image.getWidth() * 4 / 5; x++) {
                if (!titleRgb(image, x, y)) continue;
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            }
        }
        check(firstY >= 0 && maxX - minX > 45, "Missing compact HUD title");
        check(Math.abs(minX + maxX - image.getWidth()) <= 22, "Bounty title is not centered");
        return frame;
    }

    private static boolean titleRgb(BufferedImage image, int x, int y) {
        int color = image.getRGB(x, y) & 0xFFFFFF;
        return color == 0xF1CD76 || color == 0x99E49D;
    }

    private static void assertHudRendered(ClientGameTestContext context, String name) {
        assertCentered(capture(context, name));
    }

    private static BufferedImage assertBoardAboveBars(ClientGameTestContext context, String name, int vanillaFirst, int vanillaSecond) {
        var image = capture(context, name);
        var board = assertCentered(image);
        double scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
        int first = stripe(image, 0xEC3500, 96, false).y();
        int second = stripe(image, 0x7B00EC, 96, false).y();
        check(first > board.y() + 40 * scale, "First boss bar overlaps the bounty panel");
        check(second - first == vanillaSecond - vanillaFirst, "Second boss bar lost its vanilla spacing");
        return image;
    }

    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }
}
