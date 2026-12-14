package com.darkkyoung.bountyhunter.core;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LobbyReadyTest {
    @Test void everyPlayerMustAgreeToCurrentRules() {
        var gate = new LobbyReady();
        var host = UUID.randomUUID();
        var guest = UUID.randomUUID();
        var online = Set.of(host, guest);
        int rev = gate.revision();
        assertFalse(gate.complete(Set.of()));
        assertTrue(gate.confirm(host, rev));
        assertFalse(gate.confirm(host, rev));
        assertFalse(gate.complete(online));
        assertTrue(gate.confirm(guest, rev));
        assertTrue(gate.complete(online));
        assertFalse(gate.complete(Set.of(host, guest, UUID.randomUUID())));
        assertTrue(gate.cancel(guest));
        assertFalse(gate.complete(online));
        gate.invalidate();
        assertFalse(gate.confirm(guest, rev));
        assertFalse(gate.contains(host));
        assertTrue(gate.confirm(guest, gate.revision()));
        assertFalse(gate.complete(online));
    }
}
