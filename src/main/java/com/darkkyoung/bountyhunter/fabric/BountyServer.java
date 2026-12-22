package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.Catalog;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.TeamLeaderboard;
import com.darkkyoung.bountyhunter.core.MatchRules;
import java.util.UUID;
import java.util.HashMap;
import java.util.function.UnaryOperator;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import com.darkkyoung.bountyhunter.core.MatchStore;
import com.darkkyoung.bountyhunter.core.SessionBoards;
import com.darkkyoung.bountyhunter.core.ShopUsage.Product;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Snapshot;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.Submit;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.View;
import com.darkkyoung.bountyhunter.fabric.BountyPackets.PurchaseRequest;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

public final class BountyServer {
    public static final String MATCH_FILE = "bountyhunter-match.dat";
    private static final Map<MinecraftServer, WorldMatch> SESSIONS = new ConcurrentHashMap<>();

    private BountyServer() {}

    private record Travel(UUID match, SafeTravel.Search search) {}
    private record TrackingPurchase(DirectionSearch search, long paid) {}
    private record Hunt(UUID target,int until) {}
    private record Lucky(UUID match, com.darkkyoung.bountyhunter.core.LuckyDraw.Prize prize, int due) {}

    private static final class WorldMatch {
        private MatchStore store;
        private SessionBoards session;
        private boolean legacy;
        private int countdownTicks;
        private int countdownSeconds = 5;
        private boolean resetInventory;
        private final com.darkkyoung.bountyhunter.core.LobbyReady ready = new com.darkkyoung.bountyhunter.core.LobbyReady();
        private boolean lobbyDirty;
        private boolean reopenRoom;
        private UUID lastHost;
        private java.util.Set<UUID> lastEligible = java.util.Set.of();
        private void invalidateLobby() {
            ready.invalidate();
            lobbyDirty = true;
        }
        private final java.util.Set<UUID> chatMenu = new java.util.HashSet<>();
        private int playTicks;
        private MatchState persisted;
        private boolean faulted;
        private final Map<UUID, UUID> purchaseTokens = new HashMap<>();
        private final Map<UUID, String> nicknames = new HashMap<>();
        private final java.util.LinkedHashMap<UUID, TrackingPurchase> tracking = new java.util.LinkedHashMap<>();
        private final Map<UUID, Travel> travel = new HashMap<>();
        private final Map<UUID, Lucky> lucky = new HashMap<>();
        private final Map<UUID,Hunt> hunts=new HashMap<>();
        private final Map<UUID,Integer> huntCooldown=new HashMap<>();
        private final Random luckyRandom = new Random();

        private WorldMatch(MatchStore store, SessionBoards session, MatchState persisted) {
            this.store = store;
            this.session = session;
            this.persisted = persisted;
        }
    }

    public static void register() {
        BountyPackets.register();
        BountyCommands.register();
        // Respect vanilla/server restrictions; this hook only rejects attributed player-to-player damage.
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity,source,amount)->{
            if(!(entity instanceof ServerPlayer victim) || !(source.getEntity() instanceof ServerPlayer attacker)) return true;
            var session=session(victim.level().getServer());
            if(session==null) return true;
            var state=session.snapshot();
            return state.stage()!=Stage.RUNNING || !state.participants().containsKey(victim.getUUID())
                    || !state.participants().containsKey(attacker.getUUID())
                    || !state.rules().blocksAttack(attacker.getUUID(),victim.getUUID());
        });
        ServerPlayNetworking.registerGlobalReceiver(BountyPackets.ApplyNickname.TYPE, (packet, context) -> {
            var player = context.player();
            var server = player.level().getServer();
            var session = session(server);
            if (session == null || !session.snapshot().matchId().equals(packet.match()) || !setNickname(server, player, packet.name())) {
                message(player, "닉네임 설정 실패 · 게임 시작 전 한글·영문·숫자·밑줄 1~16자");
                return;
            }
            BountyMenu.setup(server, player);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(BountyServer::load);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickLobby);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickCountdown);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickGame);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickTracking);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickTravel);
        ServerTickEvents.END_SERVER_TICK.register(BountyServer::tickLucky);
        ServerPlayNetworking.registerGlobalReceiver(BountyPackets.PurchaseRequest.TYPE,
                (packet, context) -> purchase(context.player(), packet));
        ServerPlayNetworking.registerGlobalReceiver(BountyPackets.ApplyTiers.TYPE,
                (packet, context) -> applyTiers(context.player(), packet));
        ServerLifecycleEvents.BEFORE_SAVE.register((server,flush,force)->{
            var world=SESSIONS.get(server);
            if(world!=null && !world.lucky.isEmpty())
                for(var player:server.getPlayerList().getPlayers()) finishLucky(world,player,true);
        });
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> {
            if (force || !server.overworld().noSave()) save(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(BountyServer::cancelCountdown);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            var world=SESSIONS.get(server);
            if(world!=null) for(var player:server.getPlayerList().getPlayers()) finishLucky(world,player,false);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(SESSIONS::remove);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var session = session(server);
            boolean participant = session != null && session.snapshot().participants().containsKey(handler.player.getUUID());
            restoreCountdownMode(handler.player);
            var world = SESSIONS.get(server);
            if (world != null) {
                finishLucky(world,handler.player,false);
                world.purchaseTokens.remove(handler.player.getUUID());
                world.chatMenu.remove(handler.player.getUUID());
                world.invalidateLobby();
                world.tracking.remove(handler.player.getUUID());
                world.travel.remove(handler.player.getUUID());
                world.hunts.remove(handler.player.getUUID());
            }
            if (participant && countingDown(server)) cancelCountdown(server);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            restoreCountdownMode(handler.player);
            if (countingDown(server)) cancelCountdown(server);
            var world = SESSIONS.get(server);
            if (world != null) world.invalidateLobby();
            if(!canPlay(handler.player)) message(handler.player,"서버와 동일한 최신 바운티 헌터 빌드가 필요합니다.");
            syncTiers(server,handler.player);
            sync(server, handler.player, -1);
            syncRankings(server, java.util.List.of(handler.player));
            syncWallet(server, handler.player);
            BountyMenu.show(server, handler.player);
        });
        ServerPlayNetworking.registerGlobalReceiver(Submit.TYPE, (packet, context) -> {
            // Fabric invokes this callback on the server thread.
            var player = context.player();
            var server = player.level().getServer();
            if (server.getPlayerList().getPlayer(player.getUUID()) != player
                    || !canPlay(player)) return;
            var session = session(server);
            if (session != null && submit(session, player, packet, server.getTickCount())) {
                sync(server, player, packet.slot());
                syncRankings(server, server.getPlayerList().getPlayers());
                syncWallets(server);
                player.swing(packet.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                        net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                String name = player.getGameProfile().name();
                command(server, "execute as " + name + " at @s run playsound minecraft:entity.experience_orb.pickup master @s ~ ~ ~ 0.8 1.4");
                command(server, "execute as " + name + " at @s run particle minecraft:happy_villager ~ ~1 ~ 0.25 0.25 0.25 0 8 normal @s");
            }
        });
    }

    private static void applyTiers(ServerPlayer player, BountyPackets.ApplyTiers packet) {
        var server = player.level().getServer();
        var session = session(server);
        if (server.getPlayerList().getPlayer(player.getUUID()) != player || session == null
                || !session.snapshot().matchId().equals(packet.match()) || !session.catalog().expanded()
                || session.snapshot().stage() != Stage.WAITING || countingDown(server)
                || !isHost(server, player)) return;
        var candidates = session.catalog().entries().stream().map(Catalog.Entry::itemId).collect(java.util.stream.Collectors.toSet());
        if (packet.edits().entrySet().stream().anyMatch(entry -> !candidates.contains(entry.getKey())
                || !(entry.getValue().equals("default") || entry.getValue().matches("[A-F]")))) {
            message(player, "승인된 후보의 티어만 수정할 수 있습니다.");
            return;
        }
        if (configure(server, rules -> {
            for (var entry : packet.edits().entrySet()) rules = rules.tier(entry.getKey(), entry.getValue());
            return rules;
        })) {
            message(player, "티어 표를 저장했습니다.");
            if (!usesChatMenu(server,player)) BountyMenu.setup(server,player);
        }
    }

    private static void purchase(ServerPlayer player, BountyPackets.PurchaseRequest packet) {
        var server = player.level().getServer();
        var world = SESSIONS.get(server);
        var session = session(server);
        UUID id = player.getUUID();
        if (server.getPlayerList().getPlayer(id) != player || world == null || session == null
                || session.snapshot().stage() != Stage.RUNNING || !session.snapshot().matchId().equals(packet.match())
                || !canPlay(player) || !packet.token().equals(world.purchaseTokens.get(id))) return;
        world.purchaseTokens.put(id, UUID.randomUUID());
        var board = session.current(id);
        if (board == null || !ServerPlayNetworking.canSend(player, BountyPackets.Receipt.TYPE)) return;
        if (!player.isAlive() || !survival(player)) {
            receipt(player, "생존 모드에서만 구매할 수 있습니다", false);
            syncWallet(server, player);
            return;
        }
        if (world.lucky.containsKey(id)) {
            receipt(player,"룰렛 진행 중 · 잠시 후 다시 시도하세요",false);
            syncWallet(server,player);
            return;
        }
        if (packet.product()==PurchaseRequest.HUNT) {
            var state=session.snapshot();
            var target=huntTarget(server,world,state,player,leaders(state));
            long paid=state.usage(id).price(Product.HUNT);
            if(target==null || world.travel.containsKey(id) || world.tracking.containsKey(id)) {
                receipt(player,"추적 가능한 선두가 없습니다 · 차감 없음",false);
                syncWallet(server,player);return;
            }
            if(session.buyHunt(id,packet.match())!=SessionBoards.Purchase.OK) {
                receipt(player,"골드가 부족합니다",false);syncWallet(server,player);return;
            }
            int tick=server.getTickCount();
            var hunt=new Hunt(target.getUUID(),tick+600);
            world.hunts.put(id,hunt);world.huntCooldown.put(id,tick+1200);
            sendHunt(player,target,state.matchId(),600);
            receipt(player,"선두 추적 시작!"+deduction(paid),true);
            message(target,"누군가 당신을 추적하고 있습니다! (30초)");
            syncWallets(server);syncRankings(server,server.getPlayerList().getPlayers());return;
        }
        if (packet.product() == PurchaseRequest.LUCKY) {
            if (!ServerPlayNetworking.canSend(player,BountyPackets.LuckyStart.TYPE)
                    || !ServerPlayNetworking.canSend(player,BountyPackets.LuckyDone.TYPE)) {
                receipt(player,"룰렛을 지원하는 최신 모드가 필요합니다",false);
                syncWallet(server,player);
                return;
            }
            if (session.snapshot().balance(id).compareTo(java.math.BigInteger.valueOf(SessionBoards.LUCKY_PRICE))<0) {
                receipt(player,"골드가 부족합니다",false);
                syncWallet(server,player);
                return;
            }
            var roll=com.darkkyoung.bountyhunter.core.LuckyDraw.draw(session.catalog(),world.luckyRandom);
            var item=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(roll.prize().itemId()));
            if(item==net.minecraft.world.item.Items.AIR || session.buyLucky(id,packet.match())!=SessionBoards.Purchase.OK) {
                receipt(player,"룰렛 구매 실패 · 차감 없음",false);
                syncWallet(server,player);
                return;
            }
            world.lucky.put(id,new Lucky(packet.match(),roll.prize(),
                    server.getTickCount()+com.darkkyoung.bountyhunter.core.LuckyDraw.SPIN_TICKS));
            syncWallets(server);
            syncRankings(server,server.getPlayerList().getPlayers());
            ServerPlayNetworking.send(player,new BountyPackets.LuckyStart(packet.match(),roll.strip(),
                    roll.prize().tier(),koreanName(roll.prize().itemId())));
            return;
        }
        if (packet.product() == PurchaseRequest.TRACK && (world.tracking.containsKey(id) || world.hunts.containsKey(id) || world.tracking.size() >= 16
                || !ServerPlayNetworking.canSend(player, BountyPackets.Tracking.TYPE))) {
            receipt(player, "탐색 중입니다 · 잠시 후 다시 시도하세요", false);
            syncWallet(server, player);
            return;
        }
        if (world.travel.containsKey(id)) {
            receipt(player, "이동 위치 탐색 중", false);
            syncWallet(server, player);
            return;
        }
        if (packet.product() == PurchaseRequest.EYE) {
            if (session.snapshot().balance(id).compareTo(java.math.BigInteger.valueOf(session.snapshot().usage(id).price(Product.EYE))) < 0)
                receipt(player, "골드가 부족합니다", false);
            else if (!SafeTravel.eligible(player) || world.travel.size() >= 2)
                receipt(player, "지금은 이동할 수 없습니다 · 차감 없음", false);
            else {
                world.travel.put(id, new Travel(packet.match(), new SafeTravel.Search(player)));
                receipt(player, "엔더의 눈 · 안전한 위치 탐색 중", true);
            }
            syncWallet(server, player);
            return;
        }
        var usage = session.snapshot().usage(id);
        long paid = usage.price(packet.product() == PurchaseRequest.REFRESH ? Product.REFRESH : Product.TRACK);
        var result = switch (packet.product()) {
            case PurchaseRequest.REFRESH -> session.refresh(id, packet.match(), packet.slot(), packet.generation(),
                    eligible(session.catalog(), player));
            case PurchaseRequest.TRACK -> session.buyTracking(id, packet.match(), packet.slot(), packet.generation());
            default -> SessionBoards.Purchase.STALE;
        };
        if (result != SessionBoards.Purchase.OK) {
            receipt(player, switch (result) {
                case INSUFFICIENT -> "골드가 부족합니다";
                case NO_ALTERNATIVES -> "교체할 바운티 없음 · 차감 없음";
                case NO_DESTINATION -> "안전하게 이동할 수 없습니다 · 차감 없음";
                default -> "바운티가 바뀌었습니다 · 다시 선택하세요";
            }, false);
            syncWallet(server, player);
            return;
        }
        if (packet.product() == PurchaseRequest.REFRESH) {
            sync(server, player, -1);
            receipt(player, "바운티 #" + (packet.slot() + 1) + " 교체 완료" + deduction(paid), true);
        } else {
            var target = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(
                    board.slots().get(packet.slot()).entry().itemId()));
            ServerPlayNetworking.send(player, new BountyPackets.Tracking(packet.match(), "", net.minecraft.core.BlockPos.ZERO));
            world.tracking.put(id, new TrackingPurchase(new DirectionSearch(player.level(), player.blockPosition(), target), paid));
            receipt(player, "나침반 · 목표 탐색 중", true);
        }
        syncWallets(server);
        syncRankings(server, server.getPlayerList().getPlayers());
    }

    private static void tickLucky(MinecraftServer server) {
        var world=SESSIONS.get(server);
        if(world==null || world.lucky.isEmpty()) return;
        for(var entry:java.util.List.copyOf(world.lucky.entrySet())) {
            var player=server.getPlayerList().getPlayer(entry.getKey());
            if(player!=null && (server.getTickCount()-entry.getValue().due()>=0 || !player.isAlive()))
                finishLucky(world,player,true);
        }
    }

    private static void finishLucky(WorldMatch world, ServerPlayer player, boolean notify) {
        var lucky=world.lucky.remove(player.getUUID());
        if(lucky==null) return;
        var item=BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(lucky.prize().itemId()));
        boolean dropped=deliverLucky(player,new ItemStack(item,1));
        if(notify && ServerPlayNetworking.canSend(player,BountyPackets.LuckyDone.TYPE)) {
            ServerPlayNetworking.send(player,new BountyPackets.LuckyDone(lucky.match(),dropped));
        }
    }

    enum GrantResult { OK, INACTIVE, NO_SPACE, INVALID_TARGET }

    /**
     * Plan the complete grant on copies of the 36 ordinary inventory slots,
     * then apply only changed slots. Unlike /give overflow, never drop or
     * silently discard items, including in Creative. All three are atomic.
     */
    static GrantResult grantBountyItems(SessionBoards session, ServerPlayer player, int slot) {
        var board = session.current(player.getUUID());
        if (session.snapshot().stage() != Stage.RUNNING || board == null || !player.isAlive() || player.isSpectator())
            return GrantResult.INACTIVE;
        if (slot < -1 || slot >= Board.SLOT_COUNT) return GrantResult.INVALID_TARGET;
        final int mainSlots = 36; // hotbar and main storage, not armor/offhand
        var inventory = player.getInventory();
        var planned = new ItemStack[mainSlots];
        var changed = new boolean[mainSlots];
        for (int i = 0; i < mainSlots; i++) planned[i] = inventory.getItem(i).copy();
        int first = slot == -1 ? 0 : slot, end = slot == -1 ? Board.SLOT_COUNT : slot + 1;
        for (int index = first; index < end; index++) {
            var target = board.slots().get(index).entry();
            var item = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(target.itemId()));
            if (item == null || item == net.minecraft.world.item.Items.AIR || target.quantity() <= 0)
                return GrantResult.INVALID_TARGET;
            var prototype = new ItemStack(item);
            int remaining = target.quantity();
            // Prefer filling matching stacks before using empty inventory cells.
            for (int i = 0; i < mainSlots && remaining > 0; i++) {
                var stack = planned[i];
                if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, prototype)) continue;
                int count = Math.min(remaining, Math.max(0, stack.getMaxStackSize() - stack.getCount()));
                if (count > 0) { stack.grow(count); remaining -= count; changed[i] = true; }
            }
            for (int i = 0; i < mainSlots && remaining > 0; i++) {
                if (!planned[i].isEmpty()) continue;
                int count = Math.min(remaining, prototype.getMaxStackSize());
                planned[i] = new ItemStack(item, count);
                changed[i] = true;
                remaining -= count;
            }
            if (remaining != 0) return GrantResult.NO_SPACE;
        }
        for (int i = 0; i < mainSlots; i++) if (changed[i]) inventory.setItem(i, planned[i]);
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        LoggerFactory.getLogger("bountyhunter").info("Admin test item grant: player={}, slot={}", player.getUUID(), slot == -1 ? "all" : slot + 1);
        return GrantResult.OK;
    }

    static boolean grantTestGold(MinecraftServer server, ServerPlayer player, int amount) {
        var session = session(server);
        if (session == null || !player.isAlive() || player.isSpectator()
                || !session.grantGold(player.getUUID(), amount)) return false;
        sync(server, player, -1);
        syncRankings(server, server.getPlayerList().getPlayers());
        syncWallets(server);
        LoggerFactory.getLogger("bountyhunter").info("Admin test gold grant: player={}, amount={}", player.getUUID(), amount);
        return true;
    }

    /** Try ordinary inventory insertion (including stacks), then Q-like forward toss of remainder only. */
    static boolean deliverLucky(ServerPlayer player, ItemStack stack) {
        if(player.isAlive() && survival(player)) player.getInventory().add(stack);
        if(stack.isEmpty()) {
            player.containerMenu.broadcastChanges();
            return false;
        }
        var thrown=new net.minecraft.world.entity.item.ItemEntity(player.level(),player.getX(),
                player.getEyeY()-0.3,player.getZ(),stack);
        var look=player.getLookAngle();
        thrown.setDeltaMovement(look.x*0.3,look.y*0.3+0.1,look.z*0.3);
        thrown.setPickUpDelay(40);
        player.level().addFreshEntity(thrown);
        player.containerMenu.broadcastChanges();
        return true;
    }

    private static void tickTravel(MinecraftServer server) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || world.travel.isEmpty()) return;
        if (session == null || session.snapshot().stage() != Stage.RUNNING) {
            world.travel.clear(); return;
        }
        var iterator = world.travel.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var player = server.getPlayerList().getPlayer(entry.getKey());
            var travel = entry.getValue();
            if (player == null || !travel.match().equals(session.snapshot().matchId())) {
                iterator.remove(); continue;
            }
            if (survival(player) && !travel.search().step(player)) continue;
            iterator.remove();
            long paid = session.snapshot().usage(entry.getKey()).price(Product.EYE);
            var result = session.buyEye(entry.getKey(), travel.match(),
                    () -> survival(player) && SafeTravel.move(player, travel.search().destination()));
            if (result == SessionBoards.Purchase.OK)
                receipt(player, "엔더의 눈 · 이동 완료" + deduction(paid), true);
            else if (result == SessionBoards.Purchase.INSUFFICIENT)
                receipt(player, "골드가 부족합니다 · 차감 없음", false);
            else receipt(player, "안전하게 이동할 수 없습니다 · 차감 없음", false);
            syncWallets(server);
            syncRankings(server, server.getPlayerList().getPlayers());
        }
    }

    private static void tickTracking(MinecraftServer server) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || world.tracking.isEmpty()) return;
        if (session == null || session.snapshot().stage() != Stage.RUNNING) { world.tracking.clear(); return; }
        var next = world.tracking.pollFirstEntry();
        var player = server.getPlayerList().getPlayer(next.getKey());
        var search = next.getValue().search();
        if (player == null) return;
        if (player.level() != search.level()) { receipt(player, "차원 이동 · 탐색 종료", false); return; }
        if (!search.step()) { world.tracking.putLast(next.getKey(), next.getValue()); return; }
        var found = search.result();
        if (found == null) {
            receipt(player, "꽝 · 1,000 블록 범위 내 없음" + deduction(next.getValue().paid()), false);
        } else {
            ServerPlayNetworking.send(player, new BountyPackets.Tracking(session.snapshot().matchId(),
                    player.level().dimension().identifier().toString(), found));
            receipt(player, "방향 발견!" + deduction(next.getValue().paid()), true);
        }
    }

    private static String deduction(long paid) {
        return String.format(java.util.Locale.ROOT, "  −%,d G", paid);
    }

    private static void receipt(ServerPlayer player, String text, boolean success) {
        ServerPlayNetworking.send(player, new BountyPackets.Receipt(text, success));
    }

    private static void message(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[바운티 헌터] " + message));
    }

    private static java.util.Set<UUID> leaders(MatchState state) {
        if(state.rules().teamCount()==0) {
            var rows=state.standings();
            return rows.stream().takeWhile(r->r.rank()==1).map(MatchState.Standing::player).collect(java.util.stream.Collectors.toSet());
        }
        var teams=state.teamStandings();
        if(teams.isEmpty()) return java.util.Set.of();
        var first=teams.getFirst().score();
        var leading=teams.stream().filter(t->t.score().equals(first)).map(MatchState.TeamStanding::team).collect(java.util.stream.Collectors.toSet());
        return state.participants().keySet().stream().filter(id->leading.contains(state.rules().teams().get(id))).collect(java.util.stream.Collectors.toSet());
    }

    private static ServerPlayer huntTarget(MinecraftServer server,WorldMatch world,MatchState state,ServerPlayer buyer,java.util.Set<UUID> leaders) {
        UUID id=buyer.getUUID();
        if(state.rules().pvp()==MatchRules.NO_PVP || leaders.contains(id) || !state.participants().containsKey(id)
                || !buyer.isAlive() || !survival(buyer) || world.hunts.containsKey(id)
                || world.travel.containsKey(id) || world.tracking.containsKey(id)) return null;
        Integer until=world.huntCooldown.get(id);
        if(until!=null && server.getTickCount()-until<0) return null;
        return leaders.stream().sorted().map(leader->server.getPlayerList().getPlayer(leader))
                .filter(target->target!=null && target.isAlive() && survival(target) && target.level()==buyer.level())
                .findFirst().orElse(null);
    }

    private static void sendHunt(ServerPlayer buyer,ServerPlayer target,UUID match,int ticks) {
        // Chunk center is adequate for direction; no exact player coordinates or teleport.
        var pos=target.blockPosition();
        var coarse=new net.minecraft.core.BlockPos((pos.getX()>>4)*16+8,0,(pos.getZ()>>4)*16+8);
        ServerPlayNetworking.send(buyer,new BountyPackets.Tracking(match,buyer.level().dimension().identifier().toString(),coarse,ticks,true));
    }

    private static void tickHunts(MinecraftServer server,WorldMatch world,MatchState state) {
        var it=world.hunts.entrySet().iterator();
        while(it.hasNext()) {
            var e=it.next();
            var buyer=server.getPlayerList().getPlayer(e.getKey());
            var target=server.getPlayerList().getPlayer(e.getValue().target());
            int left=e.getValue().until()-server.getTickCount();
            if(left<=0 || buyer==null || target==null || !buyer.isAlive() || !target.isAlive() || !survival(buyer)
                    || !survival(target) || buyer.level()!=target.level()) {
                it.remove();
                if(buyer!=null && canPlay(buyer)) ServerPlayNetworking.send(buyer,new BountyPackets.Tracking(state.matchId(),"",net.minecraft.core.BlockPos.ZERO));
            } else if(canPlay(buyer)) sendHunt(buyer,target,state.matchId(),Math.min(600,left));
        }
    }

    private static void syncWallets(MinecraftServer server) {
        var world=SESSIONS.get(server); var session=session(server);
        if(world==null || session==null || session.snapshot().stage()!=Stage.RUNNING) return;
        var state=session.snapshot(); var balances=state.balances(); var leading=leaders(state);
        for(var player:server.getPlayerList().getPlayers())
            sendWallet(server,world,state,player,balances.get(player.getUUID()),leading);
    }

    private static void syncWallet(MinecraftServer server, ServerPlayer player) {
        var world=SESSIONS.get(server);var session=session(server);
        if(world==null || session==null || session.snapshot().stage()!=Stage.RUNNING) return;
        var state=session.snapshot();
        sendWallet(server,world,state,player,state.balance(player.getUUID()),leaders(state));
    }

    private static void sendWallet(MinecraftServer server,WorldMatch world,MatchState state,ServerPlayer player,
                                   java.math.BigInteger balance,java.util.Set<UUID> leading) {
        var id=player.getUUID();
        if(balance==null || !state.participants().containsKey(id) || !canPlay(player)) return;
        var usage=state.usage(id);
        ServerPlayNetworking.send(player,new BountyPackets.Wallet(state.matchId(),
                world.purchaseTokens.computeIfAbsent(id,ignored->UUID.randomUUID()),balance.toString(),
                state.rules().teamCount()>0,state.remainingSeconds(),usage.price(Product.TRACK),usage.price(Product.REFRESH),
                usage.price(Product.EYE),usage.price(Product.HUNT),huntTarget(server,world,state,player,leading)!=null));
    }

    private static void load(MinecraftServer server) {
        var file = server.getWorldPath(LevelResource.ROOT).resolve(MATCH_FILE);
        try {
            var catalog = PlaytestCatalog.load();
            var store = new MatchStore(file, catalog);
            MatchState state;
            boolean legacy = false;
            try {
                state = store.load();
            } catch (IOException mismatch) {
                // Only the known previous catalog is a valid fallback; corruption remains fatal.
                if (!"Match catalog mismatch".equals(mismatch.getMessage())) throw mismatch;
                catalog = PlaytestCatalog.loadPreviousFull();
                store = new MatchStore(file, catalog);
                try { state = store.load(); }
                catch (IOException fullMismatch) {
                    if (!"Match catalog mismatch".equals(fullMismatch.getMessage())) throw fullMismatch;
                catalog = PlaytestCatalog.loadBulk();
                store = new MatchStore(file, catalog);
                try { state = store.load(); }
                catch (IOException bulkMismatch) {
                    if (!"Match catalog mismatch".equals(bulkMismatch.getMessage())) throw bulkMismatch;
                    catalog = PlaytestCatalog.loadLegacy();
                    store = new MatchStore(file, catalog);
                    state = store.load();
                }
                }
                legacy = true;
            }
            var world = new WorldMatch(store, new SessionBoards(catalog, new Random(), state), state);
            world.legacy = legacy;
            SESSIONS.put(server, world);
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("bountyhunter").error(
                    "Bounty Hunter disabled for this world. Match data was not replaced: {}", file, e);
        }
    }

    private static void save(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.faulted) return;
        var state = world.session.snapshot();
        if (state == world.persisted) return;
        try {
            world.store.write(state);
            world.persisted = state;
        } catch (IOException | SecurityException e) {
            world.faulted = true;
            LoggerFactory.getLogger("bountyhunter").error("Bounty Hunter disabled after match save failure", e);
            syncAll(server);
        }
    }

    // The tag travels with vanilla player data; an interrupted countdown can be
    // recovered on login even after a crash. Only tagged survival participants change mode.
    private static final String COUNTDOWN_TAG = "bountyhunter.countdown_survival";
    private static void restoreCountdownMode(ServerPlayer player) {
        if (player.removeTag(COUNTDOWN_TAG)) {
            if (player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE)
                player.setGameMode(GameType.SURVIVAL);
        }
    }

    static int countdownSeconds(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world == null ? 5 : world.countdownSeconds;
    }
    static boolean setCountdownSeconds(MinecraftServer server, int seconds) {
        var world = SESSIONS.get(server);
        if (world == null || world.faulted || countingDown(server)
                || world.session.snapshot().stage() != Stage.WAITING
                || (seconds != 3 && seconds != 5 && seconds != 10)) return false;
        if (world.countdownSeconds != seconds) world.invalidateLobby();
        world.countdownSeconds = seconds;
        return true;
    }
    private static void restoreCountdownPlayers(MinecraftServer server, SessionBoards session) {
        for (var id : session.snapshot().participants().keySet()) {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) restoreCountdownMode(player);
        }
    }

    static boolean usesChatMenu(MinecraftServer server, ServerPlayer player) {
        var world = SESSIONS.get(server);
        return world != null && world.chatMenu.contains(player.getUUID());
    }
    static void setChatMenu(MinecraftServer server, ServerPlayer player, boolean enabled) {
        var world = SESSIONS.get(server);
        if (world != null) { if(enabled) world.chatMenu.add(player.getUUID()); else world.chatMenu.remove(player.getUUID()); }
    }
    static boolean resetsInventory(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world != null && world.resetInventory;
    }
    static boolean setInventoryReset(MinecraftServer server, boolean value) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || session == null || countingDown(server) || session.snapshot().stage() != Stage.WAITING) return false;
        if (world.resetInventory != value) world.invalidateLobby();
        world.resetInventory = value;
        return true;
    }
    static boolean countingDown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world != null && world.countdownTicks > 0;
    }

    static String nickname(MinecraftServer server, ServerPlayer player) {
        var world = SESSIONS.get(server);
        return world == null ? player.getGameProfile().name()
                : world.nicknames.getOrDefault(player.getUUID(), player.getGameProfile().name());
    }
    static boolean setNickname(MinecraftServer server, ServerPlayer player, String name) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || session == null || countingDown(server)
                || session.snapshot().stage() != Stage.WAITING) return false;
        if (name.isEmpty()) {
            if (world.nicknames.remove(player.getUUID()) != null) world.invalidateLobby();
            return true;
        }
        try { new MatchState.Participant(name, null); }
        catch (IllegalArgumentException invalid) { return false; }
        if (!name.equals(nickname(server, player))) world.invalidateLobby();
        world.nicknames.put(player.getUUID(), name);
        return true;
    }
    static Map<UUID,String> online(MinecraftServer server) {
        var result = new HashMap<UUID,String>();
        for (var player : server.getPlayerList().getPlayers())
            result.put(player.getUUID(), nickname(server, player));
        return result;
    }
    static boolean configure(MinecraftServer server, UnaryOperator<MatchRules> change) {
        var session = session(server);
        if (session == null || countingDown(server) || session.snapshot().stage() != Stage.WAITING) return false;
        try {
            var before = session.snapshot().rules();
            if (!session.configure(change.apply(before).restrict(online(server).keySet()))) return false;
            if (!before.equals(session.snapshot().rules())) SESSIONS.get(server).invalidateLobby();
            server.getPlayerList().getPlayers().forEach(p->syncTiers(server,p));
            return true;
        }
        catch (IllegalArgumentException failure) { return false; }
    }
    static void finishTeamRoll(MinecraftServer server,int previousRevision) {
        if(revision(server)==previousRevision) SESSIONS.get(server).invalidateLobby();
        BountyMenu.refresh(server,false);
    }
    // Local world owner, or the first connected operator on a dedicated server.
    static UUID host(MinecraftServer server) {
        for (var player : server.getPlayerList().getPlayers()) {
            if (server.isDedicatedServer() ? BountyCommands.isGameAdmin(player.createCommandSourceStack())
                    : BountyCommands.isLocalHost(server, player)) return player.getUUID();
        }
        return null;
    }

    static boolean isHost(MinecraftServer server, ServerPlayer player) {
        return player != null && player.getUUID().equals(host(server));
    }

    static boolean eligibleForLobby(ServerPlayer player) {
        return player != null && player.isAlive() && survival(player) && canPlay(player)
                && ServerPlayNetworking.canSend(player, BountyPackets.Lobby.TYPE);
    }

    static int revision(MinecraftServer server) { return SESSIONS.get(server).ready.revision(); }
    static boolean confirmed(MinecraftServer server, UUID id) { return SESSIONS.get(server).ready.contains(id); }

    static boolean setReady(MinecraftServer server, ServerPlayer player, int revision) {
        var world = SESSIONS.get(server);
        if (session(server) == null || countingDown(server) || world.session.snapshot().stage() != Stage.WAITING
                || player == null || server.getPlayerList().getPlayer(player.getUUID()) != player) return false;
        if (revision >= 0 && (revision != world.ready.revision() || !eligibleForLobby(player))) return false;
        world.lobbyDirty |= revision < 0 ? world.ready.cancel(player.getUUID()) : world.ready.confirm(player.getUUID(), revision);
        return true;
    }

    private static void tickLobby(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.faulted || world.countdownTicks != 0
                || world.session.snapshot().stage() != Stage.WAITING) return;
        if (!world.lobbyDirty && server.getTickCount() % 10 != 0) return;
        var eligible = new java.util.HashSet<UUID>();
        for (var player : server.getPlayerList().getPlayers()) {
            if (eligibleForLobby(player)) eligible.add(player.getUUID());
            else world.lobbyDirty |= world.ready.cancel(player.getUUID());
        }
        var host = host(server);
        if (world.lobbyDirty || !eligible.equals(world.lastEligible) || !java.util.Objects.equals(host, world.lastHost)) {
            world.lastHost = host;
            world.lastEligible = eligible;
            world.lobbyDirty = false;
            BountyMenu.refresh(server, world.reopenRoom);
            world.reopenRoom = false;
        }
    }

    static boolean beginCountdown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        var session = session(server);
        if (world == null || session == null || world.countdownTicks != 0 ||
                session.snapshot().stage() != Stage.WAITING) return false;
        var online = online(server);
        if (!world.ready.complete(online.keySet()) || !session.snapshot().rules().balanced(online.keySet())
                || !server.getPlayerList().getPlayers().stream().allMatch(BountyServer::eligibleForLobby)
                || !session.roster(online)
                || !allReady(server, session, false)) return false;
        world.invalidateLobby();
        world.countdownTicks = world.countdownSeconds * 20;
        try {
            for (var id : session.snapshot().participants().keySet()) {
                var player = server.getPlayerList().getPlayer(id);
                if (!player.addTag(COUNTDOWN_TAG)) throw new IllegalStateException("Could not mark countdown participant");
                player.setGameMode(GameType.ADVENTURE);
                BountyMenu.clearMenu(player, true);
            }
        } catch (RuntimeException failure) {
            cancelCountdown(server);
            return false;
        }
        countdownTitle(server, session, world.countdownSeconds);
        return true;
    }

    static boolean cancelCountdown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.countdownTicks <= 0) return false;
        world.countdownTicks = 0;
        world.reopenRoom = true;
        world.invalidateLobby();
        restoreCountdownPlayers(server, world.session);
        for (var id : world.session.snapshot().participants().keySet()) {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) command(server, "title " + player.getGameProfile().name() + " clear");
        }
        return true;
    }

    private static boolean allReady(MinecraftServer server, SessionBoards session, boolean countdown) {
        return session.snapshot().participants().keySet().stream().allMatch(id -> {
            var player = server.getPlayerList().getPlayer(id);
            return player != null && player.isAlive() && canPlay(player) && (countdown
                    ? player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE
                    : survival(player));
        });
    }

    private static void tickCountdown(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null || world.countdownTicks <= 0) return;
        var session = session(server);
        if (session == null || session.snapshot().stage() != Stage.WAITING || !allReady(server, session, true)) {
            cancelCountdown(server);
            server.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.literal("[바운티 헌터] 참가 상태가 변경되어 시작을 취소했습니다.")));
            return;
        }
        int remaining = --world.countdownTicks;
        if (remaining == 0) {
            restoreCountdownPlayers(server, session);
            try {
                if (!session.start(id -> eligible(session.catalog(), server.getPlayerList().getPlayer(id), !world.resetInventory))) return;
                if (world.resetInventory) {
                    for (var id : session.snapshot().participants().keySet()) {
                        var player = server.getPlayerList().getPlayer(id);
                        clearStartingInventory(player);
                    }
                    world.resetInventory = false; // destructive option is opt-in for each new round
                }
                world.playTicks = 0;
                if (session.snapshot().rules().resetTime()) command(server, "time of minecraft:overworld set 0");
            } catch (RuntimeException failure) {
                LoggerFactory.getLogger("bountyhunter").error("Game start failed", failure);
                server.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(Component.literal("[바운티 헌터] 게임 시작 실패 · /bountyhunter")));
                return;
            }
            // No menu or chat announcement after closing the countdown screen.
            syncAll(server);
            countdownTitle(server, session, 0);
        } else if (remaining % 20 == 0) {
            countdownTitle(server, session, remaining / 20);
        }
    }

    private static void tickGame(MinecraftServer server) {
        var world=SESSIONS.get(server);var session=session(server);
        if(world==null || session==null || session.snapshot().stage()!=Stage.RUNNING) return;
        if(++world.playTicks<20) return;
        world.playTicks=0;
        boolean ended=session.tickSecond();
        var state=session.snapshot();
        if(ended) { finishPresentation(server,"제한 시간 종료");return; }
        if(state.remainingSeconds()>=1 && state.remainingSeconds()<=10)
            FinalResults.countdown(server,state,state.remainingSeconds());
        tickHunts(server,world,state);
        syncWallets(server);
    }

    static void finishPresentation(MinecraftServer server,String reason) {
        var world=SESSIONS.get(server);var session=session(server);
        if(world==null || session==null || session.snapshot().stage()!=Stage.FINISHED) return;
        for(var player:server.getPlayerList().getPlayers()) finishLucky(world,player,true);
        syncAll(server);
        FinalResults.celebrate(server,session.snapshot());
        for(var player:server.getPlayerList().getPlayers()) {
            BountyMenu.show(server,player);
            message(player,reason+" · "+BountyCommands.outcome(session.snapshot()));
        }
        FinalResults.archive(server,session.snapshot());
        save(server);
    }

    private static void countdownTitle(MinecraftServer server, SessionBoards session, int second) {
        // AllBlocks BlockRaceSetupManager: five gold numbers, ascending pling, green start.
        float pitch = switch (second) { case 5 -> 0.65F; case 4 -> 0.78F; case 3 -> 0.93F; case 2 -> 1.10F; case 1 -> 1.30F; case 0 -> 1.65F; default -> 0.65F; };
        String title = second == 0 ? "시작!" : Integer.toString(second);
        String color = second == 0 ? "green" : "gold";
        for (var id : session.snapshot().participants().keySet()) {
            var player = server.getPlayerList().getPlayer(id);
            if (player == null) continue;
            String name = player.getGameProfile().name();
            command(server, "title " + name + " times " + (second == 0 ? "0 30 10" : "0 20 0"));
            command(server, "title " + name + " title {\"text\":\"" + title + "\",\"color\":\"" + color + "\",\"bold\":true}");
            command(server, "execute as " + name + " at @s run playsound minecraft:block.note_block.pling master @s ~ ~ ~ " + (second == 0 ? "1.0 " : "0.9 ") + pitch);
        }
    }

    static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    static void useLatestCatalogAfterReset(MinecraftServer server) {
        var world = SESSIONS.get(server);
        if (world == null) return;
        world.invalidateLobby();
        for(var player:server.getPlayerList().getPlayers()) command(server,"title "+player.getGameProfile().name()+" clear");
        world.reopenRoom = true;
        world.nicknames.clear();
        world.resetInventory = false;
        if (!world.legacy) return;
        var catalog = PlaytestCatalog.load();
        world.store = new MatchStore(server.getWorldPath(LevelResource.ROOT).resolve(MATCH_FILE), catalog);
        world.session = new SessionBoards(catalog, new Random(), world.session.snapshot());
        world.legacy = false;
        server.getPlayerList().getPlayers().forEach(player -> syncTiers(server, player));
    }

    static SessionBoards session(MinecraftServer server) {
        var world = SESSIONS.get(server);
        return world == null || world.faulted ? null : world.session;
    }

    private static void syncTiers(MinecraftServer server,ServerPlayer p) {
        var session=session(server);
        if(session!=null && ServerPlayNetworking.canSend(p,BountyPackets.Economy.TYPE))
            ServerPlayNetworking.send(p,new BountyPackets.Economy(session.catalog().entries().stream().allMatch(e->e.weight()==101)));
        if(session!=null && ServerPlayNetworking.canSend(p,BountyPackets.TierConfig.TYPE))
            ServerPlayNetworking.send(p,new BountyPackets.TierConfig(session.snapshot().rules().tiers()));
    }

    static boolean canPlay(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, Snapshot.TYPE)
                && ServerPlayNetworking.canSend(player,BountyPackets.Wallet.TYPE)
                && ServerPlayNetworking.canSend(player,BountyPackets.Statistics.TYPE)
                && ServerPlayNetworking.canSend(player,BountyPackets.Lobby.TYPE)
                && ServerPlayNetworking.canSend(player,BountyPackets.Tracking.TYPE)
                && ServerPlayNetworking.canSend(player,BountyPackets.Rankings.TYPE)
                && ServerPlayNetworking.canSend(player,BountyPackets.TeamRankings.TYPE);
    }

    static void syncAll(MinecraftServer server) {
        var players = server.getPlayerList().getPlayers();
        players.forEach(player -> sync(server, player, -1));
        syncRankings(server, players);
        syncWallets(server);
        var session = session(server);
        var world = SESSIONS.get(server);
        if (world != null && (session == null || session.snapshot().stage() != Stage.RUNNING)) {
            world.purchaseTokens.clear();
            world.tracking.clear();
            world.travel.clear();
            world.hunts.clear();
            world.huntCooldown.clear();
        }
    }

    private static void syncRankings(MinecraftServer server, java.util.Collection<ServerPlayer> players) {
        var session = session(server);
        var state = session == null ? null : session.snapshot();
        var standing = state != null && state.stage() == Stage.RUNNING ? state.standings() :
                java.util.List.<MatchState.Standing>of();
        var teamBoard = state != null && state.stage() == Stage.RUNNING && state.rules().teamCount() > 0
                ? TeamLeaderboard.of(state) : null;
        var top = standing.stream().limit(BountyPackets.Rankings.TOP).map(BountyServer::rankRow).toList();
        var tail = new HashMap<UUID, BountyPackets.RankRow>();
        for (int i = top.size(); i < standing.size(); i++) {
            var row = standing.get(i);
            tail.put(row.player(), rankRow(row));
        }
        for (var player : players) {
            if (!ServerPlayNetworking.canSend(player, BountyPackets.Rankings.TYPE)) continue;
            if (state == null || state.stage() != Stage.RUNNING || !state.participants().containsKey(player.getUUID())) {
                ServerPlayNetworking.send(player, BountyPackets.Rankings.empty());
                continue;
            }
            if (teamBoard != null && ServerPlayNetworking.canSend(player, BountyPackets.TeamRankings.TYPE)) {
                int team = state.rules().teams().get(player.getUUID());
                var preview = teamBoard.preview(team, player.getUUID(), BountyPackets.TeamRankings.MEMBER_LIMIT);
                ServerPlayNetworking.send(player, new BountyPackets.TeamRankings(team, teamBoard.teams(),
                        preview.members().stream().map(row -> new BountyPackets.RankRow(0, row.player(), row.name(), row.score())).toList(),
                        preview.hidden()));
                continue;
            }
            var rows = new java.util.ArrayList<>(top);
            var outside = tail.get(player.getUUID());
            if (outside != null) rows.add(outside);
            ServerPlayNetworking.send(player, new BountyPackets.Rankings(state.rules().teamCount() > 0, rows));
        }
    }

    private static BountyPackets.RankRow rankRow(MatchState.Standing row) {
        return new BountyPackets.RankRow(row.rank(), row.player(), row.name(), row.score());
    }

    private static void sync(MinecraftServer server, ServerPlayer player, int submittedSlot) {
        if (!canPlay(player)) return;
        var session = session(server);
        var board = session == null ? null : session.current(player.getUUID());
        if (board == null || session.snapshot().stage() != Stage.RUNNING) {
            ServerPlayNetworking.send(player, Snapshot.inactive());
            return;
        }
        var views = board.slots().stream().map(slot -> {
            var entry = slot.entry();
            return new View(entry.itemId(), koreanName(entry.itemId()), entry.tier(), entry.quantity(),
                    entry.reward(), slot.generation());
        }).toList();
        ServerPlayNetworking.send(player, new Snapshot(session.snapshot().matchId(), views, board.score(), submittedSlot));
    }

    static boolean submit(SessionBoards session, ServerPlayer player, Submit packet, int tick) {
        Board board = session.current(player.getUUID());
        if (board == null || !survival(player) || !player.isAlive()) return false;
        ItemStack main = player.getMainHandItem();
        if (packet.offHand() && !main.isEmpty()) return false;
        ItemStack held = packet.offHand() ? player.getOffhandItem() : main;
        if (held.isEmpty()) return false;
        return session.submit(player.getUUID(), packet.matchId(), new Board.Submission(itemId(held), held.getCount(),
                packet.slot(), packet.generation()), tick, held::shrink, eligible(session.catalog(), player));
    }

    static void clearStartingInventory(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, ItemStack.EMPTY);
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.containerMenu.broadcastChanges();
    }

    // Draw-time progression gate. Existing assignments remain valid after travel.
    private static Predicate<Catalog.Entry> eligible(Catalog catalog, ServerPlayer player) {
        return eligible(catalog, player, true);
    }
    private static Predicate<Catalog.Entry> eligible(Catalog catalog, ServerPlayer player, boolean includeInventory) {
        if (!catalog.expanded()) return e -> true;
        var possessed = new java.util.HashSet<String>();
        if (player != null && includeInventory) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (!stack.isEmpty()) possessed.add(itemId(stack));
            }
        }
        boolean nether = player != null && player.level().dimension().equals(Level.NETHER);
        boolean end = player != null && player.level().dimension().equals(Level.END);
        return e -> {
            String condition = catalog.condition(e);
            if (condition.equals("오버월드") || condition.equals("해당 바이옴/목재 확보")) return true;
            if (condition.startsWith("네더") && nether) return true;
            if (condition.startsWith("엔드 접근") && end) return true;
            return possessed.contains(e.itemId());
        };
    }

    static boolean survival(ServerPlayer player) {
        return player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static String koreanName(String id) {
        return switch (id) {
            case "minecraft:dirt" -> "흙";
            case "minecraft:cobblestone" -> "조약돌";
            case "minecraft:oak_log" -> "참나무 원목";
            case "minecraft:birch_log" -> "자작나무 원목";
            case "minecraft:sand" -> "모래";
            case "minecraft:stick" -> "막대기";
            case "minecraft:coal" -> "석탄";
            case "minecraft:iron_ingot" -> "철 주괴";
            default -> "";
        };
    }
}


