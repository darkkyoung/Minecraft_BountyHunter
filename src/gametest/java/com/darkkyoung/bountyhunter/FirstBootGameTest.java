package com.darkkyoung.bountyhunter;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;

public final class FirstBootGameTest {
    @GameTest public void versionCommandRegistered(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var minecraft = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion();
        helper.assertTrue(BountyHunter.version().endsWith("+" + minecraft.getFriendlyString()), "Missing packaged version");
        var invoked = new java.util.concurrent.atomic.AtomicBoolean();
        var source = server.createCommandSourceStack().withCallback((success, value) -> invoked.set(success && value == 1));
        server.getCommands().performPrefixedCommand(source, "bountyhunter version");
        helper.assertTrue(invoked.get(), "Common initializer did not register a working version command");
        helper.succeed();
    }
}
