package com.darkkyoung.bountyhunter.core;

import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class MatchStateTest {
    @TempDir Path folder;
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID C = UUID.fromString("00000000-0000-0000-0000-000000000003");

    private static Catalog catalog(int reward) {
        return new Catalog(List.of(
                new Catalog.Entry("minecraft:dirt", "F", 2, reward, 1),
                new Catalog.Entry("minecraft:sand", "F", 2, reward, 1),
                new Catalog.Entry("minecraft:stick", "F", 2, reward, 1),
                new Catalog.Entry("minecraft:coal", "F", 2, reward, 1)));
    }

    private static SessionBoards create(Catalog catalog) {
        return new SessionBoards(catalog, new Random(15), MatchState.waiting(UUID.randomUUID()));
    }

    private static Board.Submission held(Board b) {
        var slot = b.slots().getFirst();
        return new Board.Submission(slot.entry().itemId(), slot.entry().quantity(), 0, slot.generation());
    }

    @Test void alpha25MetricsPricingAndSaveRoundTrip() throws Exception {
        var catalog=catalog(10);
        var match=create(catalog);
        assertTrue(match.roster(java.util.Map.of(A,"Alpha",B,"Beta")));
        assertTrue(match.start());
        var id=match.snapshot().matchId();
        assertTrue(match.grantGold(A,1000));
        var request=held(match.current(A));
        assertTrue(match.submit(A,id,request,10,n->{}));
        assertFalse(match.submit(A,id,request,20,n->fail("Duplicate deducted")));
        assertEquals(SessionBoards.Purchase.OK,match.buyHunt(A,id));
        assertEquals(SessionBoards.Purchase.OK,match.buyLucky(A,id));
        assertEquals(400L,match.snapshot().usage(A).price(ShopUsage.Product.HUNT));
        assertEquals(300L,match.snapshot().usage(B).price(ShopUsage.Product.HUNT));
        assertFalse(match.tickSecond());
        assertFalse(match.tickSecond());
        var metrics=match.snapshot().metrics();
        assertTrue(metrics.complete());
        assertEquals(2,metrics.elapsedSeconds());
        assertEquals(1,metrics.player(A).submissions());
        assertEquals("F",metrics.player(A).highest());
        assertEquals(1,metrics.player(A).lucky());
        assertEquals(1000L,metrics.player(A).adminGold());
        assertEquals(0,metrics.player(B).submissions());
        assertTrue(match.finish());
        assertEquals(new java.math.BigInteger("700"),match.snapshot().balance(A));
        var store=new MatchStore(folder.resolve("alpha25.dat"),catalog);
        store.write(match.snapshot());
        assertEquals(match.snapshot(),store.load());
        assertFalse(match.tickSecond());
        assertEquals(metrics,match.snapshot().metrics());
    }

    @Test void alpha25TeamBalanceAndCombatRules() {
        UUID d=UUID.randomUUID();
        var roster=java.util.Set.of(A,B,C,d);
        var rules=MatchRules.DEFAULT.mode(2).assign(A,0).assign(B,0).assign(C,0).assign(d,1);
        assertTrue(rules.ready(roster));
        assertFalse(rules.balanced(roster));
        rules=rules.assign(C,1).combat(MatchRules.NO_FRIENDLY_FIRE);
        assertTrue(rules.balanced(roster));
        assertTrue(rules.blocksAttack(A,B));
        assertFalse(rules.blocksAttack(A,C));
        assertTrue(rules.combat(MatchRules.NO_PVP).blocksAttack(A,C));
        assertFalse(rules.combat(MatchRules.NO_PVP).blocksAttack(A,A));
    }

    @Test void adminCreditKeepsSlotsAndSpendingAndPersists() throws Exception {
        var catalog = catalog(10);
        var match = create(catalog);
        assertTrue(match.roster(java.util.Map.of(A,"Alpha",B,"Beta",C,"Gamma")));
        assertFalse(match.grantGold(A,1000));
        assertTrue(match.configure(MatchRules.DEFAULT.mode(2).assign(A,0).assign(B,0).assign(C,1)));
        assertTrue(match.start());
        var before = match.current(A);
        assertFalse(match.grantGold(A,0));
        assertFalse(match.grantGold(A,-1));
        assertFalse(match.grantGold(UUID.randomUUID(),1000));
        assertTrue(match.grantGold(A,1000));
        assertEquals(before.slots(), match.current(A).slots());
        assertEquals(1000L,match.current(A).score());
        assertEquals(java.math.BigInteger.valueOf(1000),match.snapshot().balance(B));
        assertEquals(java.math.BigInteger.ZERO,match.snapshot().balance(C));
        assertEquals(SessionBoards.Purchase.OK,match.buyEye(B,match.snapshot().matchId(),()->true));
        assertTrue(match.grantGold(A,25));
        assertEquals(java.math.BigInteger.valueOf(925),match.snapshot().balance(A));
        assertEquals(java.math.BigInteger.valueOf(100),match.snapshot().spent().get(B));
        assertFalse(match.grantGold(A,Long.MAX_VALUE));
        var store=new MatchStore(folder.resolve("admin-credit.dat"),catalog);
        store.write(match.snapshot());
        assertEquals(match.snapshot(),store.load());
        assertTrue(match.finish());
        assertFalse(match.grantGold(A,1));
    }

    @Test void adminCreditInPersonalMatchHasNoEffectOnOtherPlayer() {
        var match=create(catalog(10));
        assertTrue(match.roster(java.util.Map.of(A,"Alpha",B,"Beta")));
        assertTrue(match.start());
        var other=match.current(B);
        assertTrue(match.grantGold(A,1000));
        assertEquals(java.math.BigInteger.valueOf(1000),match.snapshot().balance(A));
        assertSame(other,match.current(B));
        assertEquals(1000,match.snapshot().standings().getFirst().score());
    }

    @Test void customDisplayNameSurvivesMatchAndStore() throws Exception {
        var catalog = catalog(10);
        var match = create(catalog);
        assertTrue(match.roster(java.util.Map.of(A, "현상금사냥꾼", B, "Player2")));
        assertTrue(match.start());
        assertTrue(match.submit(A, match.snapshot().matchId(), held(match.current(A)), 10, n -> {}));
        assertEquals("현상금사냥꾼", match.snapshot().standings().getFirst().name());
        var store = new MatchStore(folder.resolve("nickname.dat"), catalog);
        store.write(match.snapshot());
        assertEquals(match.snapshot(), store.load());
        assertThrows(IllegalArgumentException.class, () -> new MatchState.Participant("§cFake", null));
        assertThrows(IllegalArgumentException.class, () -> new MatchState.Participant("bad name", null));
        assertThrows(IllegalArgumentException.class, () -> new MatchState.Participant("a".repeat(17), null));
    }

    @Test void customDurationIsKeptAndAdjustmentStaysWithinBounds() {
        assertEquals(37, MatchRules.DEFAULT.duration(37).minutes());
        assertEquals(42, MatchRules.DEFAULT.duration(37).adjustDuration(5).minutes());
        assertEquals(1, MatchRules.DEFAULT.duration(4).adjustDuration(-15).minutes());
        assertEquals(1440, MatchRules.DEFAULT.duration(1435).adjustDuration(15).minutes());
        assertThrows(IllegalArgumentException.class, () -> MatchRules.DEFAULT.duration(1441));
    }

    @Test void teamSetupRerollsAndTimeLimitPersist() throws Exception {
        var match = create(catalog(10));
        assertTrue(match.roster(java.util.Map.of(A,"Alpha",B,"Beta",C,"Gamma")));
        var rules=MatchRules.DEFAULT.duration(1).timeReset(true).mode(2);
        assertFalse(rules.ready(match.snapshot().participants().keySet()));
        for(int i=0;i<100;i++){
            rules=rules.randomize(match.snapshot().participants().keySet(),new java.util.Random(i));
            assertTrue(rules.ready(match.snapshot().participants().keySet()));
            assertEquals(2,rules.teams().values().stream().distinct().count());
        }
        rules=rules.assign(A,0).assign(B,0).assign(C,1);
        assertTrue(match.configure(rules));
        assertTrue(match.start());
        assertEquals(60,match.snapshot().remainingSeconds());
        assertTrue(match.submit(A,match.snapshot().matchId(),held(match.current(A)),10,n->{}));
        assertTrue(match.submit(B,match.snapshot().matchId(),held(match.current(B)),10,n->{}));
        assertEquals(java.math.BigInteger.valueOf(20),match.snapshot().teamStandings().getFirst().score());
        for(int i=0;i<59;i++)assertFalse(match.tickSecond());
        assertTrue(match.tickSecond());
        assertEquals(Stage.FINISHED,match.snapshot().stage());
        assertEquals(0,match.snapshot().remainingSeconds());
        assertFalse(match.submit(C,match.snapshot().matchId(),held(match.current(C)),30,n->fail("Late submission")));
        var dir=java.nio.file.Files.createTempDirectory("bounty-rules");
        try {
            var store=new MatchStore(dir.resolve("match.dat"),catalog(10));
            store.write(match.snapshot());
            assertEquals(match.snapshot(),store.load());
        } finally {
            java.nio.file.Files.deleteIfExists(dir.resolve("match.dat"));
            java.nio.file.Files.deleteIfExists(dir);
        }
    }

    @Test void teamLeaderboardKeepsExactTotalsAndCompetitionRanks() {
        var slots = Board.start(catalog(10), new Random(19)).slots();
        var huge = new Board(slots, Long.MAX_VALUE);
        var zero = new Board(slots, 0);
        var d = new UUID(0, 4);
        var e = new UUID(0, 5);
        var rules = MatchRules.DEFAULT.mode(3).assign(A, 0).assign(B, 0).assign(C, 1).assign(d, 1).assign(e, 2);
        var state = new MatchState(new UUID(0, 30), Stage.RUNNING, java.util.Map.of(
                A, new MatchState.Participant("Alpha", huge), B, new MatchState.Participant("Bravo", huge),
                C, new MatchState.Participant("Charlie", huge), d, new MatchState.Participant("Delta", huge),
                e, new MatchState.Participant("Echo", zero)), rules, -1);

        var view = TeamLeaderboard.of(state);
        assertEquals(List.of(1, 1, 3), view.teams().stream().map(TeamLeaderboard.Team::rank).toList());
        assertEquals(List.of(0, 1, 2), view.teams().stream().map(TeamLeaderboard.Team::id).toList());
        assertEquals(java.math.BigInteger.valueOf(Long.MAX_VALUE).multiply(java.math.BigInteger.TWO), view.teams().getFirst().score());
        assertEquals(List.of(A, B), view.membersOf(0).stream().map(MatchState.Standing::player).toList());
        assertEquals(List.of(B), view.preview(0, B, 1).members().stream().map(MatchState.Standing::player).toList());
        assertEquals(1, view.preview(0, B, 1).hidden());
        assertEquals(0, view.preview(0, B, 5).hidden());
        assertTrue(TeamLeaderboard.of(MatchState.waiting(new UUID(0, 31))).teams().isEmpty());
    }

    @Test void purchasesUseAStoredTeamWalletAndReduceTeamRank() throws Exception {
        var catalog = new Catalog(java.util.stream.IntStream.range(0, 8).mapToObj(n ->
                new Catalog.Entry("minecraft:fixture_" + n, "F", 1, 10, 1)).toList());
        var slots = Board.start(catalog, new Random(42)).slots();
        var rules = MatchRules.DEFAULT.mode(2).assign(A, 0).assign(B, 0).assign(C, 1);
        var state = new MatchState(new UUID(0, 53), Stage.RUNNING, java.util.Map.of(
                A, new MatchState.Participant("Alice", new Board(slots, 0)),
                B, new MatchState.Participant("Bob", new Board(slots, 360)),
                C, new MatchState.Participant("Cy", new Board(slots, 500))), rules, 30);
        var match = new SessionBoards(catalog, new Random(43), state);
        assertEquals(SessionBoards.Purchase.NO_ALTERNATIVES, match.refresh(A, state.matchId(), 0, slots.getFirst().generation(), e -> false));
        assertEquals(java.math.BigInteger.valueOf(360), match.snapshot().balance(A));
        assertEquals(SessionBoards.Purchase.OK, match.refresh(A, state.matchId(), 0, slots.getFirst().generation(), e -> true));
        var next = match.current(A);
        assertEquals(slots.subList(1, 3), next.slots().subList(1, 3));
        assertEquals(slots.getFirst().generation() + 1, next.slots().getFirst().generation());
        assertTrue(slots.stream().noneMatch(old -> old.entry().itemId().equals(next.slots().getFirst().entry().itemId())));
        assertEquals(SessionBoards.Purchase.STALE, match.refresh(A, state.matchId(), 0, slots.getFirst().generation(), e -> true));
        assertEquals(SessionBoards.Purchase.NO_DESTINATION, match.buyEye(B, state.matchId(), () -> false));
        assertEquals(java.math.BigInteger.valueOf(310), match.snapshot().balance(A));
        assertEquals(SessionBoards.Purchase.OK, match.buyEye(B, state.matchId(), () -> true));
        assertEquals(SessionBoards.Purchase.STALE, match.buyTracking(A, state.matchId(), 0, slots.getFirst().generation()));
        assertEquals(SessionBoards.Purchase.OK, match.buyTracking(A, state.matchId(), 0, next.slots().getFirst().generation()));
        assertEquals(SessionBoards.Purchase.INSUFFICIENT, match.refresh(B, state.matchId(), 0, slots.getFirst().generation(), e -> true));
        match.tickSecond();
        assertEquals(java.math.BigInteger.TEN, match.snapshot().balance(B));
        assertEquals(java.math.BigInteger.valueOf(500), match.snapshot().balance(C));
        assertEquals(java.math.BigInteger.TEN, match.snapshot().teamStandings().getLast().score());
        assertEquals(360L, match.current(B).score(), "Earned contribution remains available in team roster");
        var store = new MatchStore(folder.resolve("shared-wallet.dat"), catalog);
        store.write(match.snapshot());
        assertEquals(match.snapshot(), store.load());
    }

    @Test void productPricesIncreaseIndependentlyAndPersistUntilNewMatch() throws Exception {
        var catalog = catalog(10);
        var slots = Board.start(catalog, new Random(42)).slots();
        var id = new UUID(0, 54);
        var rules = MatchRules.DEFAULT.mode(2).assign(A, 0).assign(B, 0).assign(C, 1);
        var match = new SessionBoards(catalog, new Random(43), new MatchState(id, Stage.RUNNING, java.util.Map.of(
                A, new MatchState.Participant("Alice", new Board(slots, 0)),
                B, new MatchState.Participant("Bob", new Board(slots, 2000)),
                C, new MatchState.Participant("Cy", new Board(slots, 0))), rules, 30));
        var product = ShopUsage.Product.TRACK;
        assertEquals(200, match.snapshot().usage(A).price(product));
        assertEquals(SessionBoards.Purchase.OK, match.buyTracking(A, id, 0, slots.getFirst().generation()));
        assertEquals(300, match.snapshot().usage(A).price(product));
        assertEquals(200, match.snapshot().usage(B).price(product));
        assertEquals(50, match.snapshot().usage(A).price(ShopUsage.Product.REFRESH));
        assertEquals(SessionBoards.Purchase.OK, match.buyTracking(A, id, 0, slots.getFirst().generation()));
        assertEquals(400, match.snapshot().usage(A).price(product));
        assertEquals(SessionBoards.Purchase.OK, match.refresh(A, id, 0, slots.getFirst().generation(), e -> true));
        assertEquals(150, match.snapshot().usage(A).price(ShopUsage.Product.REFRESH));
        assertEquals(SessionBoards.Purchase.NO_DESTINATION, match.buyEye(A, id, () -> false));
        assertEquals(100, match.snapshot().usage(A).price(ShopUsage.Product.EYE));
        assertEquals(SessionBoards.Purchase.OK, match.buyEye(A, id, () -> true));
        assertEquals(200, match.snapshot().usage(A).price(ShopUsage.Product.EYE));
        for (int i = 0; i < 3; i++) {
            assertEquals(SessionBoards.Purchase.OK, match.buyLucky(A, id));
            assertEquals(10, match.snapshot().usage(A).price(ShopUsage.Product.LUCKY));
        }
        assertEquals(java.math.BigInteger.valueOf(1320), match.snapshot().balance(B));
        assertEquals(SessionBoards.Purchase.INSUFFICIENT, match.buyTracking(C, id, 0, slots.getFirst().generation()));
        assertEquals(200, match.snapshot().usage(C).price(product));
        match.tickSecond();
        var store = new MatchStore(folder.resolve("shop-usage.dat"), catalog);
        store.write(match.snapshot());
        var restored = new SessionBoards(catalog, new Random(44), store.load());
        assertEquals(match.snapshot(), restored.snapshot());
        assertEquals(400, restored.snapshot().usage(A).price(product));
        assertTrue(restored.finish());
        assertTrue(restored.reset());
        assertEquals(ShopUsage.NONE, restored.snapshot().usage(A));
    }

    @Test void spendingChangesIndividualWinnerAndRank() {
        var catalog = catalog(10);
        var slots = Board.start(catalog, new Random(22)).slots();
        var id = new UUID(0, 81);
        var state = new MatchState(id, Stage.RUNNING, java.util.Map.of(
                A, new MatchState.Participant("Alice", new Board(slots, 200)),
                B, new MatchState.Participant("Bob", new Board(slots, 150))));
        var match = new SessionBoards(catalog, new Random(11), state);
        assertEquals(A, match.snapshot().standings().getFirst().player());
        assertEquals(SessionBoards.Purchase.OK, match.buyEye(A, id, () -> true));
        assertEquals(B, match.snapshot().standings().getFirst().player());
        assertEquals(100L, match.snapshot().standings().getLast().score());
        assertTrue(match.finish());
        assertEquals(B, match.snapshot().winners().getFirst().player());
    }

    @Test void participantMayLeaveOnlyBeforeStart() {
        var match = create(catalog(10));
        assertTrue(match.register(A, "Alpha"));
        assertTrue(match.unregister(A));
        assertFalse(match.unregister(A));
        assertFalse(match.start());
        assertTrue(match.register(A, "Alpha"));
        assertTrue(match.start());
        assertFalse(match.unregister(A));
    }

    @Test void transitionsTiesRanksAndNewMatchRejectsRequestsFromOldMatch() {
        var match = create(catalog(10));
        var oldId = match.snapshot().matchId();
        assertFalse(match.start());
        assertFalse(match.finish());
        assertFalse(match.reset());
        assertTrue(match.register(B, "Beta"));
        assertTrue(match.register(A, "Alpha"));
        assertFalse(match.register(A, "Repeat"));
        assertTrue(match.register(C, "Charlie"));
        assertTrue(match.start());
        assertFalse(match.start());
        assertFalse(match.register(UUID.randomUUID(), "Late"));
        assertFalse(match.reset());
        AtomicInteger deducted = new AtomicInteger();
        assertTrue(match.submit(A, oldId, held(match.current(A)), 1, deducted::addAndGet));
        assertTrue(match.submit(B, oldId, held(match.current(B)), 1, deducted::addAndGet));
        assertEquals(List.of(1, 1, 3), match.snapshot().standings().stream().map(MatchState.Standing::rank).toList());
        assertTrue(match.snapshot().winners().isEmpty());
        assertTrue(match.finish());
        assertEquals(List.of(A, B), match.snapshot().winners().stream().map(MatchState.Standing::player).toList());
        assertFalse(match.submit(C, oldId, held(match.current(C)), 99, deducted::addAndGet));
        assertFalse(match.finish());
        assertEquals(4, deducted.get());
        assertTrue(match.reset());
        assertNotEquals(oldId, match.snapshot().matchId());
        assertTrue(match.snapshot().participants().isEmpty());
        assertTrue(match.register(A, "Alpha"));
        assertTrue(match.start());
        assertEquals(0, match.current(A).score());
        assertFalse(match.submit(A, oldId, held(match.current(A)), 100, deducted::addAndGet));
        assertEquals(4, deducted.get());
    }

    @Test void savesAllStagesAndKeepsSlotsScoreGenerationAndRosterAcrossReload() throws IOException {
        var catalog = catalog(10);
        var file = folder.resolve("match.dat");
        var store = new MatchStore(file, catalog);
        assertEquals(Stage.WAITING, store.load().stage());
        assertFalse(Files.exists(file));
        var match = create(catalog);
        match.register(A, "Alpha");
        match.register(B, "Beta");
        store.write(match.snapshot());
        assertEquals(match.snapshot(), store.load());
        match.start();
        var id = match.snapshot().matchId();
        var oldRequest = held(match.current(A));
        assertTrue(match.submit(A, id, oldRequest, 20, n -> {}));
        store.write(match.snapshot());
        var restored = new SessionBoards(catalog, new Random(22), new MatchStore(file, catalog).load());
        assertEquals(match.snapshot(), restored.snapshot());
        assertEquals(10, restored.current(A).score());
        assertFalse(restored.submit(A, id, oldRequest, 0, n -> fail("Replayed submission consumed an item")));
        assertTrue(restored.finish());
        store.write(restored.snapshot());
        assertEquals(restored.snapshot(), store.load());
        assertEquals(A, store.load().winners().getFirst().player());
        assertEquals(Stage.WAITING, new MatchStore(folder.resolve("different-world.dat"), catalog).load().stage());
    }

    @Test void corruptAndIncompatibleDataAreRejectedWithoutOverwritingFiles() throws IOException {
        var catalog = catalog(10);
        var file = folder.resolve("match.dat");
        var store = new MatchStore(file, catalog);
        var match = create(catalog);
        match.register(A, "Alpha");
        match.start();
        store.write(match.snapshot());
        byte[] valid = Files.readAllBytes(file);
        assertThrows(IOException.class, () -> new MatchStore(file, catalog(11)).load());
        assertArrayEquals(valid, Files.readAllBytes(file));
        var corrupt = valid.clone();
        corrupt[20] ^= 1;
        Files.write(file, corrupt);
        assertThrows(IOException.class, store::load);
        assertArrayEquals(corrupt, Files.readAllBytes(file));
        Files.write(file, new byte[]{1, 2});
        assertThrows(IOException.class, store::load);
        assertArrayEquals(new byte[]{1, 2}, Files.readAllBytes(file));
    }
}


