package com.darkkyoung.bountyhunter.core;

import com.darkkyoung.bountyhunter.core.MatchState.Participant;
import com.darkkyoung.bountyhunter.core.MatchState.Stage;
import java.io.ByteArrayInputStream;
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
    private static final int VERSION = 1;
    private static final int MAX_BYTES = 1024 * 1024;
    private final Path file;
    private final Catalog catalog;
    private final Map<String, Catalog.Entry> entries = new HashMap<>();

    public MatchStore(Path file, Catalog catalog) {
        this.file = file;
        this.catalog = catalog;
        catalog.entries().forEach(e -> entries.put(e.itemId(), e));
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
            if (in.readInt() != MAGIC || in.readInt() != VERSION) throw new IOException("Unknown match format");
            var id = readUuid(in);
            var stage = Stage.valueOf(in.readUTF());
            int count = in.readInt();
            if (count < 0 || count > MatchState.MAX_PLAYERS) throw new IOException("Invalid participant count");
            var participants = new HashMap<UUID, Participant>();
            for (int i = 0; i < count; i++) {
                var player = readUuid(in);
                var name = in.readUTF();
                Board board = stage == Stage.WAITING ? null : readBoard(in);
                if (participants.putIfAbsent(player, new Participant(name, board)) != null)
                    throw new IOException("Duplicate participant id");
            }
            if (in.available() != 0) throw new IOException("Unexpected match bytes");
            return new MatchState(id, stage, participants);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid match fields", e);
        }
    }

    private Board readBoard(DataInputStream in) throws IOException {
        long score = in.readLong();
        var slots = new ArrayList<Board.Slot>(Board.SLOT_COUNT);
        for (int i = 0; i < Board.SLOT_COUNT; i++) {
            var stored = new Catalog.Entry(in.readUTF(), in.readUTF(), in.readInt(), in.readLong(), in.readInt());
            if (!catalog.accepts(entries.get(stored.itemId()), stored)) throw new IOException("Match catalog mismatch");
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
            out.writeInt(state.participants().size());
            for (var p : state.participants().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                writeUuid(out, p.getKey());
                out.writeUTF(p.getValue().name());
                var board = p.getValue().board();
                if (board == null) continue;
                out.writeLong(board.score());
                for (var slot : board.slots()) {
                    var e = slot.entry();
                    if (!catalog.accepts(entries.get(e.itemId()), e)) throw new IOException("Match catalog mismatch");
                    out.writeUTF(e.itemId());
                    out.writeUTF(e.tier());
                    out.writeInt(e.quantity());
                    out.writeLong(e.reward());
                    out.writeInt(e.weight());
                    out.writeLong(slot.generation());
                }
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
