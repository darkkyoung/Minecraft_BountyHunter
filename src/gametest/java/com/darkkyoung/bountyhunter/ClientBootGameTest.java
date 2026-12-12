package com.darkkyoung.bountyhunter;

import com.darkkyoung.bountyhunter.client.BountyClient;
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
import net.minecraft.client.gui.components.toasts.SystemToast;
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
        var properties = new Properties();
        properties.setProperty("server-ip", "127.0.0.1");
        properties.setProperty("gamemode", "survival");
        properties.setProperty("level-name", "phase3-bounty-verification");
        BountyPackets.Snapshot initial;
        BountyPackets.Snapshot completed;
        try (var server = context.worldBuilder().createServer(properties)) {
            try (var connection = server.connect()) {
                connection.waitForChunksRender();
                context.waitFor(client -> client.player != null && available(client.player.connection, "join"), 200);
                context.runOnClient(client -> {
                    var connectionCommands = client.player.connection;
                    check(available(connectionCommands, "version"), "Version command unavailable");
                    check(!available(connectionCommands, "start") && !available(connectionCommands, "end")
                            && !available(connectionCommands, "reset"), "Admin commands leaked to non-OP");
                    check(BountyClient.snapshot() == null, "No HUD before start");
                    client.player.connection.sendCommand("bountyhunter version");
                    client.player.connection.sendCommand("bountyhunter join");
                });
                server.waitFor(s -> MatchProbeGameTest.snapshot(s).participants().size() == 1, 120);
                server.runCommand("bountyhunter start");
                context.waitFor(client -> BountyClient.snapshot() != null, 200);
                initial = context.computeOnClient(client -> BountyClient.snapshot());
                check(initial.slots().size() == 3 && initial.score() == 0, "Initial HUD state");
                context.waitTicks(10);
                // Login and tutorial notifications own the upper-right corner while visible.
                context.runOnClient(client -> client.gui.toastManager().clear());
                context.waitTicks(3);
                assertHudRendered(context, "bountyhunter-phase2-initial");
                context.runOnClient(client -> SystemToast.add(client.gui.toastManager(),
                        SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                        Component.literal("Vanilla toast"), Component.literal("Bounty HUD must yield")));
                context.waitFor(client -> !((ToastManagerAccess) client.gui.toastManager())
                        .bountyhunter$occupiedSlots().isEmpty(), 100);
                context.waitTicks(4);
                check(!hasHudStripe(context, "bountyhunter-phase2-toast", true), "HUD overlaps a vanilla toast");
                context.runOnClient(client -> client.gui.toastManager().clear());

                // Non-target vanilla use must still emit its normal packet and consume the snowball.
                server.runOnServer(s -> {
                    var player = s.getPlayerList().getPlayers().getFirst();
                    player.setGameMode(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 3));
                });
                context.waitFor(client -> client.player != null
                        && client.player.getMainHandItem().is(Items.SNOWBALL)
                        && client.player.getMainHandItem().getCount() == 3, 100);
                context.getInput().pressKey(options -> options.keyUse);
                context.waitFor(client -> client.player != null && client.player.getMainHandItem().getCount() == 2, 100);
                // The client predicts consumption before the dedicated server handles the packet.
                server.waitFor(s -> s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == 2, 100);
                check(context.computeOnClient(client -> BountyClient.snapshot().equals(initial)), "Non-target changed bounty state");

                var assigned = initial.slots().getFirst();
                var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(assigned.itemId()));
                server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
                        .setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, assigned.quantity() + 2)));
                context.waitFor(client -> client.player != null && client.player.getMainHandItem().is(item)
                        && client.player.getMainHandItem().getCount() == assigned.quantity() + 2, 100);
                context.getInput().holdKeyFor(options -> options.keyUse, 8);
                context.waitFor(client -> BountyClient.snapshot().score() == assigned.reward()
                        && client.player.getMainHandItem().getCount() == 2, 100);
                completed = context.computeOnClient(client -> BountyClient.snapshot());
                check(completed.submittedSlot() == 0 && completed.slots().getFirst().generation() == assigned.generation() + 1,
                        "Actual use key did not replace the submitted slot");
                check(completed.slots().subList(1, 3).equals(initial.slots().subList(1, 3)), "Other slots were changed");
                server.runOnServer(s -> check(s.getPlayerList().getPlayers().getFirst().getMainHandItem().getCount() == 2,
                        "Exact submission count on dedicated server"));
                context.runOnClient(client -> client.gui.toastManager().clear());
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
                assertHudRendered(context, "bountyhunter-phase2-sidebar", false);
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
                check(client.player.getMainHandItem().getCount() == 2, "Vanilla inventory was not saved on stop");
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
            context.runOnClient(client -> client.player.connection.sendCommand("bountyhunter join"));
            server.waitFor(s -> MatchProbeGameTest.snapshot(s).participants().size() == 1, 100);
            server.runCommand("bountyhunter start");
            context.waitFor(client -> BountyClient.snapshot() != null, 100);
            var next = context.computeOnClient(client -> BountyClient.snapshot());
            check(!next.matchId().equals(initial.matchId()) && next.score() == 0, "New match leaked previous score or ID");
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
    }

    private static TestDedicatedServerContextImpl reopen(ClientGameTestContext context, Properties properties) {
        return new TestDedicatedServerContextImpl(context, DedicatedServerImplUtil.start(context, properties));
    }

    private static void assertHudRendered(ClientGameTestContext context, String name) {
        assertHudRendered(context, name, true);
    }

    private static void assertHudRendered(ClientGameTestContext context, String name, boolean right) {
        check(hasHudStripe(context, name, right), "Rendered bounty title stripe missing: " + name);
    }

    private static boolean hasHudStripe(ClientGameTestContext context, String name, boolean right) {
        // The title bar is a solid opaque gold stripe. Require a contiguous run, not
        // just the existence of a screenshot or a HUD data object.
        try {
            var image = ImageIO.read(context.takeScreenshot(name).toFile());
            for (int y = 0; y < Math.min(140, image.getHeight() / 3); y++) {
                int run = 0;
                int start = right ? image.getWidth() / 2 : 0;
                int end = right ? image.getWidth() : image.getWidth() / 2;
                for (int x = start; x < end; x++) {
                    if ((image.getRGB(x, y) & 0xFFFFFF) == 0xF1CD76) {
                        if (++run >= 64) return true;
                    } else run = 0;
                }
            }
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void check(boolean ok, String description) {
        if (!ok) throw new AssertionError(description);
    }
}
