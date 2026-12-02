package com.darkkyoung.bountyhunter;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

public final class BountyHunter implements ModInitializer {
    public static String version() {
        return loadedVersion("bountyhunter");
    }

    private static String loadedVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id).orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
    }

    static String bootReport() {
        return "바운티 헌터 " + version() + " · Minecraft " + loadedVersion("minecraft")
                + " · Fabric Loader " + loadedVersion("fabricloader") + " · 첫 실행 개발 빌드";
    }

    @Override public void onInitialize() {
        LoggerFactory.getLogger("bountyhunter").info("Bounty Hunter {} initialized (first boot)", version());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            dispatcher.register(Commands.literal("bountyhunter").then(Commands.literal("version").executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal(bootReport()), false);
                return 1;
            }))));
    }
}
