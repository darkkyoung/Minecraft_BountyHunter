package com.darkkyoung.bountyhunter.core;

import com.darkkyoung.bountyhunter.core.MatchState.Participant;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import com.darkkyoung.bountyhunter.core.ShopUsage.Product;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Function;
import java.util.random.RandomGenerator;

/** Mutable aggregate confined to one server thread. Persist its immutable snapshot on world save. */
public final class SessionBoards {
    public static final int REFRESH_PRICE = Product.REFRESH.basePrice, TRACK_PRICE = Product.TRACK.basePrice, EYE_PRICE = Product.EYE.basePrice, LUCKY_PRICE = Product.LUCKY.basePrice;
    public enum Purchase { OK, INACTIVE, INSUFFICIENT, NO_ALTERNATIVES, NO_DESTINATION, STALE }

    private final Map<UUID, Integer> lastSubmission = new HashMap<>();
    private final Catalog baseCatalog;
    private Catalog catalog;
    private final RandomGenerator random;
    private MatchState state;

    public SessionBoards(Catalog catalog, RandomGenerator random, MatchState state) {
        this.baseCatalog = catalog;
        this.catalog = catalog.withTiers(state.rules().tiers());
        this.random = random;
        this.state = state;
    }

    public MatchState snapshot() { return state; }
    public Catalog catalog() { return catalog; }
    public boolean configure(MatchRules rules) {
        if (state.stage() != Stage.WAITING) return false;
        var updated = baseCatalog.withTiers(rules.tiers());
        state = new MatchState(state.matchId(),Stage.WAITING,state.participants(),rules,-1);
        catalog = updated;
        return true;
    }
    public boolean roster(Map<UUID,String> online) {
        if (state.stage() != Stage.WAITING || online.size() > MatchState.MAX_PLAYERS) return false;
        var players = new HashMap<UUID,Participant>();
        online.forEach((id,name) -> players.put(id,new Participant(name,null)));
        state = new MatchState(state.matchId(),Stage.WAITING,players,state.rules().restrict(online.keySet()),-1);
        return true;
    }
    /** Decrement exactly one second of server play; -1 is unlimited. */
    public boolean tickSecond() {
        if (state.stage() != Stage.RUNNING) return false;
        int remaining = state.remainingSeconds()<0 ? -1 : Math.max(0,state.remainingSeconds()-1);
        state = new MatchState(state.matchId(),remaining == 0 ? Stage.FINISHED : Stage.RUNNING,state.participants(),state.rules(),remaining,state.spent(),state.shopUsage(),state.metrics().tick());
        return remaining == 0;
    }

    public boolean register(UUID player, String name) {
        if (state.stage() != Stage.WAITING || state.participants().containsKey(player)
                || state.participants().size() >= MatchState.MAX_PLAYERS) return false;
        replace(player, new Participant(name, null));
        return true;
    }

    public boolean unregister(UUID player) {
        if (state.stage() != Stage.WAITING || !state.participants().containsKey(player)) return false;
        var players = new HashMap<>(state.participants());
        players.remove(player);
        state = new MatchState(state.matchId(), Stage.WAITING, players,state.rules(),-1);
        return true;
    }

    public boolean start() { return start(id -> e -> true); }
    public boolean start(Function<UUID, Predicate<Catalog.Entry>> eligibility) {
        if (state.stage() != Stage.WAITING || state.participants().isEmpty() || !state.rules().balanced(state.participants().keySet())) return false;
        var players = new HashMap<UUID, Participant>();
        state.participants().forEach((id, p) -> players.put(id, new Participant(p.name(), Board.start(catalog, random, eligibility.apply(id)))));
        state = new MatchState(state.matchId(), Stage.RUNNING, players,state.rules(),state.rules().minutes()==0 ? -1 : state.rules().minutes()*60,Map.of(),Map.of(),MatchMetrics.NEW);
        return true;
    }

    public boolean finish() {
        if (state.stage() != Stage.RUNNING) return false;
        state = new MatchState(state.matchId(), Stage.FINISHED, state.participants(),state.rules(),state.remainingSeconds(),state.spent(),state.shopUsage(),state.metrics());
        return true;
    }

    public boolean reset() {
        if (state.stage() != Stage.FINISHED) return false;
        state = new MatchState(UUID.randomUUID(),Stage.WAITING,Map.of(),state.rules().restrict(Set.of()),-1);
        lastSubmission.clear();
        return true;
    }

    public Board current(UUID player) {
        var participant = state.participants().get(player);
        return participant == null ? null : participant.board();
    }

    public boolean submit(UUID player, UUID matchId, Board.Submission submission, int tick, IntConsumer deduct) {
        return submit(player, matchId, submission, tick, deduct, e -> true);
    }
    public boolean submit(UUID player, UUID matchId, Board.Submission submission, int tick, IntConsumer deduct, Predicate<Catalog.Entry> allowed) {
        if (state.stage() != Stage.RUNNING || !state.matchId().equals(matchId)) return false;
        Board before = current(player);
        Integer last = lastSubmission.get(player);
        if (before == null || (last != null && Integer.compareUnsigned(tick - last, 4) < 0)) return false;
        var transition = before.submit(submission, catalog, random, allowed);
        if (transition.isEmpty()) return false;
        var result = transition.get();
        // The adapter supplies the actual stack mutation, on the same server thread.
        var next = new Participant(state.participants().get(player).name(), result.board());
        deduct.accept(result.consumed());
        replace(player, next, state.metrics().submit(player,before.slots().get(submission.slot()).entry().tier()));
        lastSubmission.put(player, tick);
        return true;
    }

    /** Administrator test credit; no submission, slot change, purchase or client-supplied item. */
    public boolean grantGold(UUID player, long amount) {
        Board before = current(player);
        if (state.stage() != Stage.RUNNING || before == null || amount <= 0
                || before.score() > Long.MAX_VALUE - amount) return false;
        replace(player, new Participant(state.participants().get(player).name(),
                new Board(before.slots(), before.score() + amount)), state.metrics().grant(player,amount));
        return true;
    }

    public Purchase refresh(UUID player, UUID match, int slot, long generation, Predicate<Catalog.Entry> allowed) {
        if (!active(player, match)) return Purchase.INACTIVE;
        Board before = current(player);
        if (slot < 0 || slot >= Board.SLOT_COUNT || before.slots().get(slot).generation() != generation) return Purchase.STALE;
        if (state.balance(player).compareTo(BigInteger.valueOf(state.usage(player).price(Product.REFRESH))) < 0) return Purchase.INSUFFICIENT;
        var excluded = new HashSet<String>();
        before.slots().forEach(row -> excluded.add(row.entry().itemId()));
        if (generation == Long.MAX_VALUE || catalog.entries().stream().filter(allowed).allMatch(e -> excluded.contains(e.itemId())))
            return Purchase.NO_ALTERNATIVES;
        var slots = new ArrayList<>(before.slots());
        slots.set(slot, new Board.Slot(catalog.draw(excluded, random, allowed), generation + 1));
        charge(player, Product.REFRESH, new Board(slots, before.score()));
        return Purchase.OK;
    }

    public Purchase buyEye(UUID player, UUID match, java.util.function.BooleanSupplier teleport) {
        if (!active(player, match)) return Purchase.INACTIVE;
        if (state.balance(player).compareTo(BigInteger.valueOf(state.usage(player).price(Product.EYE))) < 0) return Purchase.INSUFFICIENT;
        if (!teleport.getAsBoolean()) return Purchase.NO_DESTINATION;
        charge(player, Product.EYE, current(player));
        return Purchase.OK;
    }

    public Purchase buyHunt(UUID player,UUID match) {
        if(!active(player,match)) return Purchase.INACTIVE;
        if(state.balance(player).compareTo(BigInteger.valueOf(state.usage(player).price(Product.HUNT)))<0) return Purchase.INSUFFICIENT;
        charge(player,Product.HUNT,current(player));
        return Purchase.OK;
    }

    public Purchase buyLucky(UUID player, UUID match) {
        if (!active(player, match)) return Purchase.INACTIVE;
        if (state.balance(player).compareTo(BigInteger.valueOf(state.usage(player).price(Product.LUCKY))) < 0) return Purchase.INSUFFICIENT;
        charge(player, Product.LUCKY, current(player));
        return Purchase.OK;
    }

    public Purchase buyTracking(UUID player, UUID match, int slot, long generation) {
        if (!active(player, match)) return Purchase.INACTIVE;
        Board before = current(player);
        if (slot < 0 || slot >= Board.SLOT_COUNT || before.slots().get(slot).generation() != generation) return Purchase.STALE;
        if (state.balance(player).compareTo(BigInteger.valueOf(state.usage(player).price(Product.TRACK))) < 0) return Purchase.INSUFFICIENT;
        charge(player, Product.TRACK, before);
        return Purchase.OK;
    }

    private boolean active(UUID player, UUID match) {
        return state.stage() == Stage.RUNNING && state.matchId().equals(match) && current(player) != null;
    }

    private void charge(UUID player, Product product, Board board) {
        var usage = state.usage(player);
        long price = usage.price(product);
        var history = new HashMap<>(state.shopUsage());
        if (product != Product.LUCKY) history.put(player, usage.purchased(product));
        var members = new HashMap<>(state.participants());
        members.put(player, new Participant(members.get(player).name(), board));
        var spent = new HashMap<>(state.spent());
        spent.merge(player, BigInteger.valueOf(price), BigInteger::add);
        state = new MatchState(state.matchId(), state.stage(), members, state.rules(), state.remainingSeconds(), spent, history,product==Product.LUCKY?state.metrics().lucky(player):state.metrics());
    }

    private void replace(UUID player, Participant participant) {
        replace(player,participant,state.metrics());
    }
    private void replace(UUID player, Participant participant, MatchMetrics metrics) {
        var players = new HashMap<>(state.participants());
        players.put(player, participant);
        state = new MatchState(state.matchId(), state.stage(), players,state.rules(),state.remainingSeconds(),state.spent(),state.shopUsage(),metrics);
    }
}


