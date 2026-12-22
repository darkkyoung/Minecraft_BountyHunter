package com.darkkyoung.bountyhunter.core;

import com.darkkyoung.bountyhunter.core.MatchState.Participant;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import java.io.ByteArrayInputStream;
import java.math.BigInteger;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.CRC32;

/** Bounded, versioned match file with a corruption checksum and checked atomic replacement. */
public final class MatchStore {
    private static final int MAGIC = 0x42484D53; // BHMS
    private static final int VERSION = 5;
    private static final int MAX_BYTES = 1024 * 1024;
    private final Path file;
    private final Catalog catalog;


    public MatchStore(Path file, Catalog catalog) {
        this.file = file;
        this.catalog = catalog;

    }

    public MatchState load() throws IOException {
        byte[] bytes;
        try (var in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            bytes = in.readNBytes(MAX_BYTES + 1);
        } catch (NoSuchFileException missing) {
            return MatchState.waiting(UUID.randomUUID());
        }
        if (bytes.length < 41 || bytes.length > MAX_BYTES) throw new IOException("Invalid match file length");
        int length = bytes.length - Integer.BYTES;
        if (checksum(bytes, length) != ByteBuffer.wrap(bytes, length, Integer.BYTES).getInt())
            throw new IOException("Match checksum mismatch");
        try (var in = new DataInputStream(new ByteArrayInputStream(bytes, 0, length))) {
            if (in.readInt() != MAGIC) throw new IOException("Unknown match format");
            int version = in.readInt();
            if (version < 1 || version > VERSION) throw new IOException("Unknown match format");
            var id = readUuid(in);
            var stage = Stage.valueOf(in.readUTF());
            var rules = version == 1 ? MatchRules.DEFAULT : readRules(in,version);
            int remaining = version == 1 ? -1 : in.readInt();
            var effective = catalog.withTiers(rules.tiers());
            var entries = index(effective);
            int count = in.readInt();
            if (count < 0 || count > MatchState.MAX_PLAYERS) throw new IOException("Invalid participant count");
            var participants = new HashMap<UUID, Participant>();
            for (int i = 0; i < count; i++) {
                var player = readUuid(in);
                var name = in.readUTF();
                Board board = stage == Stage.WAITING ? null : readBoard(in,effective,entries);
                if (participants.putIfAbsent(player, new Participant(name, board)) != null)
                    throw new IOException("Duplicate participant id");
            }
            var spent = new HashMap<UUID, BigInteger>();
            if (version >= 3) {
                int n = in.readInt();
                if (n < 0 || n > count) throw new IOException("Invalid wallet count");
                for (int i = 0; i < n; i++) {
                    UUID player = readUuid(in);
                    String amount = in.readUTF();
                    if (!amount.matches("[0-9]{1,22}") || spent.putIfAbsent(player, new BigInteger(amount)) != null)
                        throw new IOException("Invalid wallet record");
                }
            }
            var shopUsage = new HashMap<UUID, ShopUsage>();
            if (version >= 4) {
                int n = in.readInt();
                if (n < 0 || n > count) throw new IOException("Invalid shop history count");
                for (int i = 0; i < n; i++) {
                    UUID player = readUuid(in);
                    var usage = new ShopUsage(in.readInt(), in.readInt(), in.readInt(),version>=5?in.readInt():0);
                    if (shopUsage.putIfAbsent(player, usage) != null) throw new IOException("Duplicate shop history");
                }
            }
            var metrics=MatchMetrics.legacy(stage,rules,remaining);
            if(version>=5) {
                int elapsed=in.readInt(); boolean complete=in.readBoolean(); int n=in.readInt();
                if(n<0 || n>count) throw new IOException("Invalid statistics count");
                var stats=new HashMap<UUID,MatchMetrics.PlayerStats>();
                for(int i=0;i<n;i++) {
                    UUID player=readUuid(in);
                    var tiers=new ArrayList<Integer>(6);
                    for(int tier=0;tier<6;tier++) tiers.add(in.readInt());
                    if(stats.putIfAbsent(player,new MatchMetrics.PlayerStats(tiers,in.readInt(),in.readLong()))!=null)
                        throw new IOException("Duplicate statistics record");
                }
                metrics=new MatchMetrics(elapsed,complete,stats);
            }
            if (in.available() != 0) throw new IOException("Unexpected match bytes");
            return new MatchState(id, stage, participants,rules,remaining,spent,shopUsage,metrics);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid match fields", e);
        }
    }

    private Board readBoard(DataInputStream in,Catalog effective,Map<String,Catalog.Entry> entries) throws IOException {
        long score = in.readLong();
        var slots = new ArrayList<Board.Slot>(Board.SLOT_COUNT);
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var stored = new Catalog.Entry(in.readUTF(), in.readUTF(), in.readInt(), in.readLong(), in.readInt());
            if (!effective.accepts(entries.get(stored.itemId()), stored)) throw new IOException("Match catalog mismatch");
            slots.add(new Board.Slot(stored, in.readLong()));
        }
        return new Board(slots, score);
    }

    public void write(MatchState state) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            writeUuid(out, state.matchId());
            out.writeUTF(state.stage().name());
            writeRules(out,state.rules());
            out.writeInt(state.remainingSeconds());
            var effective = catalog.withTiers(state.rules().tiers());
            var entries = index(effective);
            out.writeInt(state.participants().size());
            for (var p : state.participants().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                writeUuid(out, p.getKey());
                out.writeUTF(p.getValue().name());
                var board = p.getValue().board();
                if (board == null) continue;
                out.writeLong(board.score());
                for (var slot : board.slots()) {
                    var e = slot.entry();
                    if (!effective.accepts(entries.get(e.itemId()), e)) throw new IOException("Match catalog mismatch");
                    out.writeUTF(e.itemId());
                    out.writeUTF(e.tier());
                    out.writeInt(e.quantity());
                    out.writeLong(e.reward());
                    out.writeInt(e.weight());
                    out.writeLong(slot.generation());
                }
            }
            out.writeInt(state.spent().size());
            for (var entry : state.spent().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                writeUuid(out, entry.getKey());
                out.writeUTF(entry.getValue().toString());
            }
            out.writeInt(state.shopUsage().size());
            for (var entry : state.shopUsage().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                writeUuid(out, entry.getKey());
                out.writeInt(entry.getValue().track());
                out.writeInt(entry.getValue().refresh());
                out.writeInt(entry.getValue().eye());
                out.writeInt(entry.getValue().hunt());
            }
            out.writeInt(state.metrics().elapsedSeconds()); out.writeBoolean(state.metrics().complete());
            out.writeInt(state.metrics().players().size());
            for(var e:state.metrics().players().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                writeUuid(out,e.getKey());
                for(int n:e.getValue().tiers()) out.writeInt(n);
                out.writeInt(e.getValue().lucky()); out.writeLong(e.getValue().adminGold());
            }
            var payload = bytes.toByteArray();
            if (payload.length + Integer.BYTES > MAX_BYTES) throw new IOException("Match exceeds size limit");
            out.writeInt(checksum(payload, payload.length));
        }
        Path target = file.toAbsolutePath();
        Path temp = Files.createTempFile(target.getParent(), ".bountyhunter-match-", ".tmp");
        try {
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                var buffer = ByteBuffer.wrap(bytes.toByteArray());
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            // Do not fall back to a partially-written destination if atomic rename fails.
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static Map<String,Catalog.Entry> index(Catalog c) {
        var result = new HashMap<String,Catalog.Entry>();
        c.entries().forEach(e -> result.put(e.itemId(),e)); return result;
    }
    private static MatchRules readRules(DataInputStream in,int version) throws IOException {
        int minutes=in.readInt(); boolean reset=in.readBoolean(); int count=in.readInt();
        int n=in.readInt(); if(n<0 || n>MatchState.MAX_PLAYERS) throw new IOException("Invalid team count");
        var teams=new HashMap<UUID,Integer>();
        for(int i=0;i<n;i++) if(teams.put(readUuid(in),in.readInt())!=null) throw new IOException("Duplicate team member");
        int m=in.readInt(); if(m<0||m>1686) throw new IOException("Invalid tier count");
        var tiers=new HashMap<String,String>();
        for(int i=0;i<m;i++) if(tiers.put(in.readUTF(),in.readUTF())!=null) throw new IOException("Duplicate tier override");
        return new MatchRules(minutes,reset,count,teams,tiers,version>=5?in.readUnsignedByte():MatchRules.VANILLA);
    }
    private static void writeRules(DataOutputStream out, MatchRules rules) throws IOException {
        out.writeInt(rules.minutes()); out.writeBoolean(rules.resetTime()); out.writeInt(rules.teamCount());
        out.writeInt(rules.teams().size());
        for(var e:rules.teams().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            writeUuid(out,e.getKey()); out.writeInt(e.getValue());
        }
        out.writeInt(rules.tiers().size());
        for(var e:rules.tiers().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            out.writeUTF(e.getKey()); out.writeUTF(e.getValue());
        }
        out.writeByte(rules.pvp());
    }
    private static int checksum(byte[] bytes, int length) {
        var crc = new CRC32();
        crc.update(bytes, 0, length);
        return (int) crc.getValue();
    }

    private static UUID readUuid(DataInputStream in) throws IOException { return new UUID(in.readLong(), in.readLong()); }

    private static void writeUuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }
}

