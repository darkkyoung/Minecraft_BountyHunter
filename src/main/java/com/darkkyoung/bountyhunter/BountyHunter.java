package com.darkkyoung.bountyhunter;

import com.darkkyoung.bountyhunter.fabric.BountyServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class BountyHunter implements ModInitializer {
    public static String version() {
        return loadedVersion("bountyhunter");
    }

    private static String loadedVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id).orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
    }

    public static String bootReport() {
        return "바운티 헌터 " + version() + " · Minecraft " + loadedVersion("minecraft")
                + " · Fabric Loader " + loadedVersion("fabricloader") + " · 경기 운영 개발 빌드";
    }

    @Override public void onInitialize() {
        LoggerFactory.getLogger("bountyhunter").info("Bounty Hunter {} initialized (Phase 3 match playtest)", version());
        BountyServer.register();
    }
}
