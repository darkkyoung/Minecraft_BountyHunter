package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import java.util.Random;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class BountyServerGameTest {
    @GameTest public void adminBountyGrantAtomicAndExact(GameTestHelper helper) {
        var player=helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        var catalog=new com.darkkyoung.bountyhunter.core.Catalog(java.util.List.of(
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:dirt","F",2,10,1),
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:sand","F",3,10,1),
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:diamond_sword","C",1,800,1),
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:stick","F",1,10,1)));
        var targets=java.util.List.of("minecraft:dirt","minecraft:sand","minecraft:diamond_sword");
        var slots=targets.stream().map(id->catalog.entries().stream().filter(e->e.itemId().equals(id))
                .findFirst().map(e->new Board.Slot(e,1)).orElseThrow()).toList();
        var board=new Board(slots,0);
        var session=new SessionBoards(catalog,new Random(42),new MatchState(UUID.randomUUID(),
                MatchState.Stage.RUNNING,java.util.Map.of(player.getUUID(),new MatchState.Participant("Tester",board))));
        var inv=player.getInventory();
        inv.setItem(0,new ItemStack(Items.DIRT,63));
        player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.SHIELD));
        helper.assertTrue(BountyServer.grantBountyItems(session,player,0)==BountyServer.GrantResult.OK
                && inv.getItem(0).getCount()==64 && inv.getItem(1).is(Items.DIRT)
                && inv.getItem(1).getCount()==1,"Grant must add exact quantity and merge stacks");
        helper.assertTrue(BountyServer.grantBountyItems(session,player,1)==BountyServer.GrantResult.OK
                && inv.getItem(2).is(Items.SAND) && inv.getItem(2).getCount()==3,"Slot two grant");
        helper.assertTrue(BountyServer.grantBountyItems(session,player,2)==BountyServer.GrantResult.OK
                && inv.getItem(3).is(Items.DIAMOND_SWORD),"Slot three grant");
        for(int i=0;i<36;i++)inv.setItem(i,new ItemStack(Items.COBBLESTONE,64));
        inv.setItem(0,new ItemStack(Items.DIRT,62));
        inv.setItem(1,ItemStack.EMPTY);
        helper.assertTrue(BountyServer.grantBountyItems(session,player,-1)==BountyServer.GrantResult.NO_SPACE
                && inv.getItem(0).getCount()==62 && inv.getItem(1).isEmpty(),"No partial grant when last target cannot fit, even in Creative");
        inv.setItem(2,ItemStack.EMPTY);
        helper.assertTrue(BountyServer.grantBountyItems(session,player,-1)==BountyServer.GrantResult.OK
                && inv.getItem(0).getCount()==64 && inv.getItem(1).is(Items.SAND) && inv.getItem(1).getCount()==3
                && inv.getItem(2).is(Items.DIAMOND_SWORD) && player.getOffhandItem().is(Items.SHIELD),
                "All three targets granted, other cells unchanged");
        helper.assertTrue(session.current(player.getUUID())==board,"No score, generation or slot change");
        helper.assertTrue(BountyServer.grantBountyItems(session,player,3)==BountyServer.GrantResult.INVALID_TARGET,"Reject invalid index");
        session.finish();
        helper.assertTrue(BountyServer.grantBountyItems(session,player,0)==BountyServer.GrantResult.INACTIVE,"Reject finished match");
        helper.succeed();
    }

    @GameTest public void compassRangeAndLanding(GameTestHelper helper) {
        helper.assertTrue(SafeTravel.within(2000, 0) && !SafeTravel.within(2001, 0)
                && !SafeTravel.within(1500, 1500), "Travel radius must be circular and inclusive");
        var level = helper.getLevel();
        var target = helper.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
        level.setBlockAndUpdate(target, net.minecraft.world.level.block.Blocks.BEACON.defaultBlockState());
        for (int distance : new int[] {1000, 1001}) {
            var search = new DirectionSearch(level, target.offset(distance, 0, 0), Items.BEACON);
            int steps = 0;
            while (!search.step() && ++steps < 500) {}
            helper.assertTrue(steps < 500 && (distance == 1000 ? target.equals(search.result()) : search.result() == null),
                    "Sphere boundary failed at " + distance);
        }
        var player = helper.makeMockServerPlayerInLevel();
        helper.assertTrue(!SafeTravel.safe(player, target), "Occupied feet are unsafe");
        level.setBlockAndUpdate(target, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(target.below(), net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState());
        helper.assertTrue(!SafeTravel.safe(player, target), "Magma is unsafe");
        helper.succeed();
    }

    @GameTest public void luckyDeliveryAndOverflow(GameTestHelper helper) {
        var player=helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(0,new ItemStack(Items.DIRT,63));
        var dirt=new ItemStack(Items.DIRT);
        helper.assertTrue(!BountyServer.deliverLucky(player,dirt) && dirt.isEmpty()
                && player.getInventory().getItem(0).getCount()==64,"Lucky dirt must merge into inventory");
        for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        var item=new ItemStack(Items.DIAMOND);
        helper.assertTrue(BountyServer.deliverLucky(player,item),"Full inventory must use world drop");
        for(int i=0;i<36;i++)helper.assertTrue(player.getInventory().getItem(i).getCount()==64
                && player.getInventory().getItem(i).is(Items.COBBLESTONE),"Overflow must not replace existing items");
        helper.succeed();
    }

    @GameTest public void clearStartingInventoryOnly(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().setItem(0,new ItemStack(Items.DIRT,64));
        player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.SHIELD));
        player.getEnderChestInventory().setItem(0,new ItemStack(Items.DIAMOND));
        BountyServer.clearStartingInventory(player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty(), "Starting inventory not cleared");
        for(int i=0;i<player.getInventory().getContainerSize();i++)
            helper.assertTrue(player.getInventory().getItem(i).isEmpty(),"Inventory slot not cleared");
        helper.assertTrue(player.getEnderChestInventory().getItem(0).is(Items.DIAMOND),"Ender chest must remain intact");
        helper.succeed();
    }

    @GameTest public void blazeRodFourToTwo(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var catalog = new com.darkkyoung.bountyhunter.core.Catalog(java.util.List.of(
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:blaze_rod", "C", 2, 400, 1),
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:dirt", "F", 1, 10, 1),
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:sand", "F", 1, 10, 1),
                new com.darkkyoung.bountyhunter.core.Catalog.Entry("minecraft:stick", "F", 1, 10, 1)));
        var id = UUID.randomUUID();
        var board = new Board(catalog.entries().subList(0, 3).stream().map(e -> new Board.Slot(e, 1)).toList(), 0);
        var state = new MatchState(id, MatchState.Stage.RUNNING, java.util.Map.of(player.getUUID(), new MatchState.Participant("BlazeTester", board)));
        var session = new SessionBoards(catalog, new Random(123), state);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLAZE_ROD, 4));
        var packet = new Submit(id, 0, 1, false);
        helper.assertTrue(BountyServer.submit(session, player, packet, 40), "Blaze submission must succeed");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "Four rods minus two equals two");
        helper.assertTrue(session.current(player.getUUID()).score() == 400, "Exact reward once");
        helper.assertTrue(!BountyServer.submit(session, player, packet, 60) && player.getMainHandItem().getCount() == 2, "Duplicate must not consume remaining rods");
        helper.succeed();
    }

    @GameTest public void twoMockPlayersThreeSlotsAndServerInventory(GameTestHelper helper) {
        var id = UUID.randomUUID();
        var session = new SessionBoards(PlaytestCatalog.loadBulk(), new Random(41), MatchState.waiting(id));
        var a = helper.makeMockServerPlayerInLevel();
        var b = helper.makeMockServerPlayerInLevel();
        a.setGameMode(GameType.SURVIVAL);
        b.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(session.register(a.getUUID(), "PlayerA") && session.register(b.getUUID(), "PlayerB")
                && session.start(), "Two registered players must be able to start");
        var first = session.current(a.getUUID());
        var second = session.current(b.getUUID());
        helper.assertTrue(!a.getUUID().equals(b.getUUID()) && first.slots().size() == 3
                && second.slots().size() == 3, "Separate three-slot boards required");
        int tick = 40;
        for (int slot = 0; slot < Board.SLOT_COUNT; slot++) {
            var before = session.current(a.getUUID());
            var target = before.slots().get(slot);
            var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(target.entry().itemId()));
            var packet = new Submit(id, slot, target.generation(), false);
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 8));
            helper.assertTrue(!BountyServer.submit(session, a, packet, tick)
                    && a.getMainHandItem().getCount() == 8, "Wrong held item must not change inventory");
            int held = Math.min(new ItemStack(item).getMaxStackSize(), target.entry().quantity() + 2);
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, held));
            a.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(item, held));
            helper.assertTrue(!BountyServer.submit(session, a, new Submit(id, slot, target.generation(), true), tick),
                    "Off-hand request cannot bypass priority for a matching main hand");
            helper.assertTrue(BountyServer.submit(session, a, packet, tick), "Valid request should submit");
            var after = session.current(a.getUUID());
            helper.assertTrue(a.getMainHandItem().getCount() == held - target.entry().quantity()
                    && a.getOffhandItem().getCount() == held, "Only exact quantity in submitting hand");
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
        var offhand = new Submit(id, 0, target.generation(), true);
        a.setGameMode(GameType.CREATIVE);
        helper.assertTrue(!BountyServer.submit(session, a, offhand, tick), "Creative cannot submit");
        a.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(BountyServer.submit(session, a, offhand, tick) && a.getOffhandItem().isEmpty(),
                "Off hand works without a matching main hand");
        helper.assertTrue(session.current(b.getUUID()) == second, "Other player stayed unchanged");
        helper.assertTrue(session.finish() && session.snapshot().winners().getFirst().player().equals(a.getUUID()),
                "Highest scoring player wins");
        var ended = session.current(a.getUUID()).slots().getFirst();
        var endedItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(ended.entry().itemId()));
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(endedItem, ended.entry().quantity()));
        helper.assertTrue(!BountyServer.submit(session, a, new Submit(id, 0, ended.generation(), false), tick + 20)
                && a.getMainHandItem().getCount() == ended.entry().quantity(), "After finish, score and inventory are frozen");
        helper.succeed();
    }
}

