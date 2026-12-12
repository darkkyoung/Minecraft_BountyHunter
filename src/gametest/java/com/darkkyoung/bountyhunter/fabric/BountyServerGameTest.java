package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class BountyServerGameTest {
    @GameTest public void twoMockPlayersThreeSlotsAndServerInventory(GameTestHelper helper) {
        var session = new SessionBoards(PlaytestCatalog.load(), new Random(41));
        var a = helper.makeMockServerPlayerInLevel();
        var b = helper.makeMockServerPlayerInLevel();
        a.setGameMode(GameType.SURVIVAL);
        b.setGameMode(GameType.SURVIVAL);
        var first = session.join(a.getUUID());
        var second = session.join(b.getUUID());
        helper.assertTrue(!a.getUUID().equals(b.getUUID()) && first.slots().size() == 3
                && second.slots().size() == 3, "Separate three-slot boards required");
        int tick = 40;
        for (int slot = 0; slot < Board.SLOT_COUNT; slot++) {
            var before = session.current(a.getUUID());
            var target = before.slots().get(slot);
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(target.entry().itemId()));
            var packet = new Submit(slot, target.generation(), false);
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 8));
            helper.assertTrue(!BountyServer.submit(session, a, packet, tick)
                    && a.getMainHandItem().getCount() == 8, "Wrong held item must not change inventory");
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, target.entry().quantity() + 2));
            a.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(item, target.entry().quantity() + 2));
            helper.assertTrue(!BountyServer.submit(session, a, new Submit(slot, target.generation(), true), tick),
                    "Off-hand request cannot bypass priority for a matching main hand");
            helper.assertTrue(BountyServer.submit(session, a, packet, tick), "Valid request should submit");
            var after = session.current(a.getUUID());
            helper.assertTrue(a.getMainHandItem().getCount() == 2
                    && a.getOffhandItem().getCount() == target.entry().quantity() + 2, "Only exact quantity in submitting hand");
            helper.assertTrue(after.score() == before.score() + target.entry().reward()
                    && after.slots().get(slot).generation() == target.generation() + 1, "Score and selected slot transition");
            for (int j = 0; j < Board.SLOT_COUNT; j++)
                if (j != slot) helper.assertTrue(before.slots().get(j).equals(after.slots().get(j)), "Other slots unchanged");
            helper.assertTrue(!BountyServer.submit(session, a, packet, tick)
                    && !BountyServer.submit(session, a, packet, tick + 10)
                    && session.current(a.getUUID()) == after, "Duplicate and stale requests are rejected");
            tick += 20;
        }
        var board = session.current(a.getUUID());
        var target = board.slots().getFirst();
        var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(target.entry().itemId()));
        a.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        a.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(item, target.entry().quantity()));
        var offhand = new Submit(0, target.generation(), true);
        a.setGameMode(GameType.CREATIVE);
        helper.assertTrue(!BountyServer.submit(session, a, offhand, tick), "Creative cannot submit");
        a.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(BountyServer.submit(session, a, offhand, tick) && a.getOffhandItem().isEmpty(),
                "Off hand works without a matching main hand");
        helper.assertTrue(session.current(b.getUUID()) == second
                && session.join(a.getUUID()) == session.current(a.getUUID()), "Other player and rejoin retained");
        helper.succeed();
    }
}
