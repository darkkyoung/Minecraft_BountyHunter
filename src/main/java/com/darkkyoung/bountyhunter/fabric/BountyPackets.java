package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Board;
import com.darkkyoung.bountyhunter.core.MatchState;
import com.darkkyoung.bountyhunter.core.TeamLeaderboard;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class BountyPackets {
    private BountyPackets() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Submit.TYPE, Submit.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Snapshot.TYPE, Snapshot.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(MenuUi.TYPE, MenuUi.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TierConfig.TYPE, TierConfig.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Rankings.TYPE, Rankings.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TeamRankings.TYPE, TeamRankings.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Receipt.TYPE, Receipt.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Wallet.TYPE, Wallet.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Statistics.TYPE, Statistics.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Tracking.TYPE, Tracking.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenGuide.TYPE, OpenGuide.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PurchaseRequest.TYPE, PurchaseRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ApplyTiers.TYPE, ApplyTiers.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenNickname.TYPE, OpenNickname.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ApplyNickname.TYPE, ApplyNickname.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Lobby.TYPE, Lobby.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TeamRoll.TYPE, TeamRoll.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Economy.TYPE, Economy.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LuckyStart.TYPE, LuckyStart.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LuckyDone.TYPE, LuckyDone.CODEC);
    }

    public record Submit(UUID matchId, int slot, long generation, boolean offHand) implements CustomPacketPayload {
        public static final Type<Submit> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "submit_v2"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Submit> CODEC = StreamCodec.of(
                (buf, packet) -> {
                    buf.writeUUID(packet.matchId());
                    buf.writeByte(packet.slot());
                    buf.writeVarLong(packet.generation());
                    buf.writeBoolean(packet.offHand());
                }, buf -> new Submit(buf.readUUID(), buf.readUnsignedByte(), buf.readVarLong(), buf.readBoolean()));
        @Override public Type<Submit> type() { return TYPE; }
    }

    /** Sent before menu lines or the first countdown title. */
    public record MenuUi(boolean closeChat) implements CustomPacketPayload {
        public static final Type<MenuUi> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "menu_ui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MenuUi> CODEC = StreamCodec.of(
                (buf, packet) -> buf.writeBoolean(packet.closeChat()), buf -> new MenuUi(buf.readBoolean()));
        @Override public Type<MenuUi> type() { return TYPE; }
    }

    public record TierConfig(java.util.Map<String,String> tiers) implements CustomPacketPayload {
        public TierConfig { tiers=java.util.Map.copyOf(tiers); }
        public static final Type<TierConfig> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","tier_config"));
        public static final StreamCodec<RegistryFriendlyByteBuf,TierConfig> CODEC = StreamCodec.of(
                (buf,p)->{
                    buf.writeVarInt(p.tiers().size());
                    p.tiers().forEach((id,tier)->{buf.writeUtf(id,96);buf.writeUtf(tier,1);});
                },buf->{
                    int n=buf.readVarInt();
                    if(n<0||n>1686)throw new IllegalArgumentException("Invalid tier configuration");
                    var result=new java.util.HashMap<String,String>();
                    for(int i=0;i<n;i++)result.put(buf.readUtf(96),buf.readUtf(1));
                    return new TierConfig(result);
                });
        @Override public Type<TierConfig> type(){return TYPE;}
    }

    public record RankRow(int rank, UUID player, String name, long score) {}

    /** Bounded individual standings. The final row may be the local player outside the top list. */
    public record Rankings(boolean teams, List<RankRow> rows) implements CustomPacketPayload {
        public static final int TOP = 6;
        public Rankings { rows = List.copyOf(rows); }
        public static final Type<Rankings> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "rankings_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rankings> CODEC = StreamCodec.of(
                (buf, packet) -> {
                    buf.writeBoolean(packet.teams());
                    buf.writeVarInt(packet.rows().size());
                    for (var row : packet.rows()) {
                        buf.writeVarInt(row.rank());
                        buf.writeUUID(row.player());
                        buf.writeUtf(row.name(), 32);
                        buf.writeVarLong(row.score());
                    }
                }, buf -> {
                    boolean teams = buf.readBoolean();
                    int size = buf.readVarInt();
                    if (size < 0 || size > TOP + 1) throw new IllegalArgumentException("Invalid ranking size");
                    var rows = new ArrayList<RankRow>(size);
                    for (int i = 0; i < size; i++) rows.add(new RankRow(buf.readVarInt(), buf.readUUID(), buf.readUtf(32), buf.readVarLong()));
                    return new Rankings(teams, rows);
                });
        public static Rankings empty() { return new Rankings(false, List.of()); }
        @Override public Type<Rankings> type() { return TYPE; }
    }

    /** Separate payload so the previous development build keeps its existing ranking codec. */
    public record TeamRankings(int ownTeam, List<TeamLeaderboard.Team> teams, List<RankRow> members, int hidden)
            implements CustomPacketPayload {
        public static final int MEMBER_LIMIT = 5;
        private static final int TOTAL_DIGITS = 22; // MAX_PLAYERS times Long.MAX_VALUE
        public static final Type<TeamRankings> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "team_rankings_v1"));
        public TeamRankings {
            teams = List.copyOf(teams);
            members = List.copyOf(members);
            int teamCount = teams.size();
            if (teamCount < 2 || teamCount > 4 || members.isEmpty() || members.size() > MEMBER_LIMIT
                    || hidden < 0 || hidden > MatchState.MAX_PLAYERS - members.size()
                    || teams.stream().noneMatch(row -> row.id() == ownTeam)
                    || teams.stream().anyMatch(row -> row.id() < 0 || row.id() >= teamCount
                            || row.rank() < 1 || row.rank() > teamCount || row.score().signum() < 0))
                throw new IllegalArgumentException("Invalid team rankings");
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, TeamRankings> CODEC = StreamCodec.of(
                (buf, packet) -> {
                    buf.writeByte(packet.ownTeam());
                    buf.writeByte(packet.teams().size());
                    for (var team : packet.teams()) {
                        buf.writeByte(team.id());
                        buf.writeByte(team.rank());
                        buf.writeUtf(team.score().toString(), TOTAL_DIGITS);
                    }
                    buf.writeByte(packet.members().size());
                    for (var row : packet.members()) {
                        buf.writeUUID(row.player());
                        buf.writeUtf(row.name(), 32);
                        buf.writeVarLong(row.score());
                    }
                    buf.writeVarInt(packet.hidden());
                }, buf -> {
                    int ownTeam = buf.readUnsignedByte(), count = buf.readUnsignedByte();
                    if (count < 2 || count > 4) throw new IllegalArgumentException("Invalid team count");
                    var teams = new ArrayList<TeamLeaderboard.Team>(count);
                    for (int i = 0; i < count; i++) {
                        int id = buf.readUnsignedByte(), rank = buf.readUnsignedByte();
                        teams.add(new TeamLeaderboard.Team(rank, id, new BigInteger(buf.readUtf(TOTAL_DIGITS))));
                    }
                    int size = buf.readUnsignedByte();
                    if (size < 1 || size > MEMBER_LIMIT) throw new IllegalArgumentException("Invalid team member count");
                    var members = new ArrayList<RankRow>(size);
                    for (int i = 0; i < size; i++)
                        members.add(new RankRow(0, buf.readUUID(), buf.readUtf(32), buf.readVarLong()));
                    return new TeamRankings(ownTeam, teams, members, buf.readVarInt());
                });
        @Override public Type<TeamRankings> type() { return TYPE; }
    }

    public record Wallet(UUID match, UUID token, String gold, boolean shared, int seconds, long trackPrice, long refreshPrice, long eyePrice, long huntPrice, boolean huntAvailable) implements CustomPacketPayload {
        public static final Type<Wallet> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "wallet_v3"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Wallet> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeUUID(p.match()); buf.writeUUID(p.token()); buf.writeUtf(p.gold(), 22);
                    buf.writeBoolean(p.shared()); buf.writeVarInt(p.seconds());
                    buf.writeVarLong(p.trackPrice()); buf.writeVarLong(p.refreshPrice()); buf.writeVarLong(p.eyePrice()); buf.writeVarLong(p.huntPrice()); buf.writeBoolean(p.huntAvailable()); },
                buf -> new Wallet(buf.readUUID(), buf.readUUID(), buf.readUtf(22), buf.readBoolean(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),buf.readVarLong(),buf.readBoolean()));
        public long price(int product) {
            return switch (product) {
                case PurchaseRequest.TRACK -> trackPrice;
                case PurchaseRequest.REFRESH -> refreshPrice;
                case PurchaseRequest.EYE -> eyePrice;
                case PurchaseRequest.HUNT -> huntPrice;
                case PurchaseRequest.LUCKY -> com.darkkyoung.bountyhunter.core.SessionBoards.LUCKY_PRICE;
                default -> throw new IllegalArgumentException("Unknown shop product");
            };
        }
        @Override public Type<Wallet> type() { return TYPE; }
    }

    public record StatRow(UUID id, String name, int rank, int team, long earned, String spent,
                          List<Integer> tiers, int track, int refresh, int eye, int hunt, int lucky, long adminGold) {
        public StatRow { tiers=List.copyOf(tiers); if(tiers.size()!=6) throw new IllegalArgumentException("Invalid tiers"); }
        public long submissions() { return tiers.stream().mapToLong(Integer::longValue).sum(); }
    }

    public record Statistics(UUID match, int elapsed, boolean complete, String winner,
                             List<TeamLeaderboard.Team> teams, List<StatRow> rows) implements CustomPacketPayload {
        public Statistics {
            teams=List.copyOf(teams); rows=List.copyOf(rows);
            if (elapsed<0 || teams.size()>4 || rows.size()>MatchState.MAX_PLAYERS)
                throw new IllegalArgumentException("Invalid match statistics");
        }
        public static final Type<Statistics> TYPE=new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","statistics_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Statistics> CODEC=StreamCodec.of(
                (buf,p)->{
                    buf.writeUUID(p.match());buf.writeVarInt(p.elapsed());buf.writeBoolean(p.complete());buf.writeUtf(p.winner(),256);
                    buf.writeByte(p.teams().size());
                    for(var t:p.teams()) { buf.writeByte(t.id());buf.writeByte(t.rank());buf.writeUtf(t.score().toString(),22); }
                    buf.writeVarInt(p.rows().size());
                    for(var r:p.rows()) {
                        buf.writeUUID(r.id());buf.writeUtf(r.name(),16);buf.writeVarInt(r.rank());buf.writeByte(r.team());
                        buf.writeVarLong(r.earned());buf.writeUtf(r.spent(),22);
                        for(int n:r.tiers()) buf.writeVarInt(n);
                        buf.writeVarInt(r.track());buf.writeVarInt(r.refresh());buf.writeVarInt(r.eye());buf.writeVarInt(r.hunt());
                        buf.writeVarInt(r.lucky());buf.writeVarLong(r.adminGold());
                    }
                },buf->{
                    UUID match=buf.readUUID();int elapsed=buf.readVarInt();boolean complete=buf.readBoolean();String winner=buf.readUtf(256);
                    int count=buf.readUnsignedByte();if(count>4) throw new IllegalArgumentException("Invalid team count");
                    var teams=new ArrayList<TeamLeaderboard.Team>(count);
                    for(int i=0;i<count;i++) { int id=buf.readUnsignedByte(), rank=buf.readUnsignedByte(); teams.add(new TeamLeaderboard.Team(rank,id,new BigInteger(buf.readUtf(22)))); }
                    int n=buf.readVarInt();if(n<0||n>MatchState.MAX_PLAYERS) throw new IllegalArgumentException("Invalid statistics count");
                    var rows=new ArrayList<StatRow>(n);
                    for(int i=0;i<n;i++){
                        UUID id=buf.readUUID();String name=buf.readUtf(16);int rank=buf.readVarInt(), team=buf.readByte();
                        long earned=buf.readVarLong();String spent=buf.readUtf(22);var tiers=new ArrayList<Integer>(6);
                        for(int j=0;j<6;j++) tiers.add(buf.readVarInt());
                        rows.add(new StatRow(id,name,rank,team,earned,spent,tiers,buf.readVarInt(),buf.readVarInt(),
                                buf.readVarInt(),buf.readVarInt(),buf.readVarInt(),buf.readVarLong()));
                    }
                    return new Statistics(match,elapsed,complete,winner,teams,rows);
                });
        @Override public Type<Statistics> type(){return TYPE;}
    }

    public record Receipt(String text, boolean success) implements CustomPacketPayload {
        public static final Type<Receipt> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "receipt_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Receipt> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeUtf(p.text(), 80); buf.writeBoolean(p.success()); },
                buf -> new Receipt(buf.readUtf(80), buf.readBoolean()));
        @Override public Type<Receipt> type() { return TYPE; }
    }

    public record PurchaseRequest(UUID match, UUID token, int product, int slot, long generation) implements CustomPacketPayload {
        public static final int TRACK = 0, REFRESH = 1, EYE = 2, LUCKY = 3, HUNT = 4;
        public static final Type<PurchaseRequest> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "purchase_v3"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PurchaseRequest> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeUUID(p.match()); buf.writeUUID(p.token()); buf.writeByte(p.product()); buf.writeByte(p.slot()); buf.writeVarLong(p.generation()); },
                buf -> new PurchaseRequest(buf.readUUID(), buf.readUUID(), buf.readByte(), buf.readByte(), buf.readVarLong()));
        @Override public Type<PurchaseRequest> type() { return TYPE; }
    }

    public record LuckyStart(UUID match, List<String> strip, String tier, String name) implements CustomPacketPayload {
        public LuckyStart {
            strip=List.copyOf(strip);
            if(strip.size()!=com.darkkyoung.bountyhunter.core.LuckyDraw.STRIP_SIZE || !tier.matches("[A-FX]"))
                throw new IllegalArgumentException("Invalid roulette");
        }
        public static final Type<LuckyStart> TYPE=new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","lucky_start_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf,LuckyStart> CODEC=StreamCodec.of(
                (buf,p)->{buf.writeUUID(p.match());for(var id:p.strip())buf.writeUtf(id,96);buf.writeUtf(p.tier(),1);buf.writeUtf(p.name(),64);},
                buf->{var match=buf.readUUID();var strip=new ArrayList<String>();
                    for(int i=0;i<com.darkkyoung.bountyhunter.core.LuckyDraw.STRIP_SIZE;i++)strip.add(buf.readUtf(96));
                    return new LuckyStart(match,strip,buf.readUtf(1),buf.readUtf(64));});
        @Override public Type<LuckyStart> type(){return TYPE;}
    }

    public record LuckyDone(UUID match, boolean dropped) implements CustomPacketPayload {
        public static final Type<LuckyDone> TYPE=new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","lucky_done_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf,LuckyDone> CODEC=StreamCodec.of(
                (buf,p)->{buf.writeUUID(p.match());buf.writeBoolean(p.dropped());},
                buf->new LuckyDone(buf.readUUID(),buf.readBoolean()));
        @Override public Type<LuckyDone> type(){return TYPE;}
    }

    public record Tracking(UUID match, String dimension, net.minecraft.core.BlockPos position, int ticks, boolean hunter) implements CustomPacketPayload {
        public Tracking(UUID match,String dimension,net.minecraft.core.BlockPos position) { this(match,dimension,position,TICKS,false); }
        public Tracking { if(ticks<0 || ticks>600) throw new IllegalArgumentException("Invalid tracking time"); }
        public static final int TICKS = 200;
        public static final Type<Tracking> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "tracking_v2"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tracking> CODEC = StreamCodec.of(
                (buf, p) -> { buf.writeUUID(p.match()); buf.writeUtf(p.dimension(), 128); buf.writeBlockPos(p.position()); buf.writeVarInt(p.ticks()); buf.writeBoolean(p.hunter()); },
                buf -> new Tracking(buf.readUUID(), buf.readUtf(128), buf.readBlockPos(),buf.readVarInt(),buf.readBoolean()));
        @Override public Type<Tracking> type() { return TYPE; }
    }

    public record Economy(boolean single) implements CustomPacketPayload {
        public static final Type<Economy> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","economy_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Economy> CODEC = StreamCodec.of(
                (buf,p)->buf.writeBoolean(p.single()),buf->new Economy(buf.readBoolean()));
        @Override public Type<Economy> type(){return TYPE;}
    }
    public record TeamRoll(int teams,int team,int revision) implements CustomPacketPayload {
        public TeamRoll {
            if(teams<2 || teams>4 || team<0 || team>=teams || revision<0) throw new IllegalArgumentException("Invalid team roll");
        }
        public static final Type<TeamRoll> TYPE=new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","team_roll_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf,TeamRoll> CODEC=StreamCodec.of(
                (buf,p)->{buf.writeByte(p.teams());buf.writeByte(p.team());buf.writeVarInt(p.revision());},
                buf->new TeamRoll(buf.readUnsignedByte(),buf.readUnsignedByte(),buf.readVarInt()));
        @Override public Type<TeamRoll> type(){return TYPE;}
    }

    public record LobbyMember(UUID id,String name,int team,boolean host,boolean confirmed,boolean eligible) {}
    public record Lobby(int page, boolean admin, String nickname, int minutes, int teams, boolean resetTime,
                        boolean resetInventory, boolean ready, int revision, int countdown, int pvp, List<LobbyMember> members) implements CustomPacketPayload {
        public Lobby { members=List.copyOf(members); }
        public static final int ROOM = 4, UPDATE = 255;
        public boolean canStart() {
            return admin && ready && !members.isEmpty() && members.stream().allMatch(m -> m.confirmed() && m.eligible());
        }
        public static final Type<Lobby> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter","lobby_v3"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Lobby> CODEC = StreamCodec.of(
                (buf,p)->{
                    buf.writeByte(p.page());buf.writeBoolean(p.admin());buf.writeUtf(p.nickname(),16);
                    buf.writeVarInt(p.minutes());buf.writeByte(p.teams());buf.writeBoolean(p.resetTime());
                    buf.writeBoolean(p.resetInventory());buf.writeBoolean(p.ready());
                    buf.writeVarInt(p.revision());buf.writeByte(p.countdown());buf.writeByte(p.pvp());buf.writeVarInt(p.members().size());
                    for(var m:p.members()){buf.writeUUID(m.id());buf.writeUtf(m.name(),16);buf.writeByte(m.team());
                        buf.writeBoolean(m.host());buf.writeBoolean(m.confirmed());buf.writeBoolean(m.eligible());}
                },buf->{
                    int page=buf.readUnsignedByte();boolean admin=buf.readBoolean();String name=buf.readUtf(16);
                    int minutes=buf.readVarInt(),teams=buf.readUnsignedByte();boolean time=buf.readBoolean(),inventory=buf.readBoolean(),ready=buf.readBoolean();
                    int revision=buf.readVarInt(), countdown=buf.readUnsignedByte(),pvp=buf.readUnsignedByte();
                    int n=buf.readVarInt();if(n<0||n>MatchState.MAX_PLAYERS)throw new IllegalArgumentException("Invalid lobby size");
                    var members=new ArrayList<LobbyMember>(n);
                    for(int i=0;i<n;i++)members.add(new LobbyMember(buf.readUUID(),buf.readUtf(16),buf.readByte(),buf.readBoolean(),buf.readBoolean(),buf.readBoolean()));
                    return new Lobby(page,admin,name,minutes,teams,time,inventory,ready,revision,countdown,pvp,members);
                });
        @Override public Type<Lobby> type(){return TYPE;}
    }

    public record OpenNickname(UUID match, String name, String account) implements CustomPacketPayload {
        public static final Type<OpenNickname> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "open_nickname_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenNickname> CODEC = StreamCodec.of(
                (buf,p)->{buf.writeUUID(p.match());buf.writeUtf(p.name(),16);buf.writeUtf(p.account(),16);},
                buf->new OpenNickname(buf.readUUID(),buf.readUtf(16),buf.readUtf(16)));
        @Override public Type<OpenNickname> type(){return TYPE;}
    }
    public record ApplyNickname(UUID match, String name) implements CustomPacketPayload {
        public static final Type<ApplyNickname> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "apply_nickname_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ApplyNickname> CODEC = StreamCodec.of(
                (buf,p)->{buf.writeUUID(p.match());buf.writeUtf(p.name(),16);},
                buf->new ApplyNickname(buf.readUUID(),buf.readUtf(16)));
        @Override public Type<ApplyNickname> type(){return TYPE;}
    }

    public record OpenGuide(UUID match) implements CustomPacketPayload {
        public static final Type<OpenGuide> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "open_tier_guide"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuide> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeUUID(p.match()), buf -> new OpenGuide(buf.readUUID()));
        @Override public Type<OpenGuide> type() { return TYPE; }
    }

    public record ApplyTiers(UUID match, java.util.Map<String, String> edits) implements CustomPacketPayload {
        public static final Type<ApplyTiers> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "apply_tier_edits"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ApplyTiers> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeUUID(p.match()); buf.writeVarInt(p.edits().size());
                    p.edits().forEach((id, tier) -> { buf.writeUtf(id, 96); buf.writeUtf(tier, 7); });
                }, buf -> {
                    UUID match = buf.readUUID();
                    int count = buf.readVarInt();
                    if (count < 0 || count > 1686) throw new IllegalArgumentException("Invalid tier edit count");
                    var changes = new java.util.HashMap<String, String>();
                    for (int n = 0; n < count; n++) changes.put(buf.readUtf(96), buf.readUtf(7));
                    return new ApplyTiers(match, java.util.Map.copyOf(changes));
                });
        @Override public Type<ApplyTiers> type() { return TYPE; }
    }

    public record View(String itemId, String koreanName, String tier, int quantity, long reward, long generation) {}

    public record Snapshot(UUID matchId, List<View> slots, long score, int submittedSlot)
            implements CustomPacketPayload {
        public Snapshot { slots = List.copyOf(slots); }
        public static Snapshot inactive() { return new Snapshot(null, List.of(), 0, -1); }
        public boolean active() { return matchId != null; }
        public static final Type<Snapshot> TYPE = new Type<>(Identifier.fromNamespaceAndPath("bountyhunter", "board_v2"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = StreamCodec.of(
                (buf, packet) -> {
                    buf.writeBoolean(packet.active());
                    if (!packet.active()) return;
                    buf.writeUUID(packet.matchId());
                    for (View view : packet.slots()) {
                        buf.writeUtf(view.itemId(), 96);
                        buf.writeUtf(view.koreanName(), 32);
                        buf.writeUtf(view.tier(), 1);
                        buf.writeVarInt(view.quantity());
                        buf.writeVarLong(view.reward());
                        buf.writeVarLong(view.generation());
                    }
                    buf.writeVarLong(packet.score());
                    buf.writeByte(packet.submittedSlot());
                }, buf -> {
                    if (!buf.readBoolean()) return Snapshot.inactive();
                    UUID matchId = buf.readUUID();
                    var slots = new ArrayList<View>(Board.SLOT_COUNT);
                    for (int i = 0; i < Board.SLOT_COUNT; i++)
                        slots.add(new View(buf.readUtf(96), buf.readUtf(32), buf.readUtf(1),
                                buf.readVarInt(), buf.readVarLong(), buf.readVarLong()));
                    return new Snapshot(matchId, slots, buf.readVarLong(), buf.readByte());
                });
        @Override public Type<Snapshot> type() { return TYPE; }

        public int indexOf(String itemId) {
            for (int i = 0; i < slots.size(); i++) if (slots.get(i).itemId().equals(itemId)) return i;
            return -1;
        }
    }
}

