package com.darkkyoung.bountyhunter.core;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Session-only consent. A click from an older rules/roster snapshot cannot ready a player. */
public final class LobbyReady {
    private final Set<UUID> confirmed = new HashSet<>();
    private int revision;
    public int revision() { return revision; }
    public boolean contains(UUID id) { return confirmed.contains(id); }
    public boolean complete(Set<UUID> online) { return !online.isEmpty() && confirmed.equals(online); }
    public boolean confirm(UUID id, int seen) { return seen == revision && confirmed.add(id); }
    public boolean cancel(UUID id) { return confirmed.remove(id); }
    public void invalidate() {
        confirmed.clear();
        revision = revision == Integer.MAX_VALUE ? 0 : revision + 1;
    }
}
