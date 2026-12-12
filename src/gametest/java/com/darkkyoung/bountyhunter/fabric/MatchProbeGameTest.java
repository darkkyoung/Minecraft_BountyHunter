package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.MatchState;
import net.minecraft.server.MinecraftServer;

/** Test-only bridge; never packaged into the public mod JAR. */
public final class MatchProbeGameTest {
    private MatchProbeGameTest() {}

    public static MatchState snapshot(MinecraftServer server) {
        var session = BountyServer.session(server);
        return session == null ? null : session.snapshot();
    }
}
