package com.darkkyoung.bountyhunter;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class FirstBootGameTest {
    @GameTest public void versionCommandRegistered(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var dispatcher = server.getCommands().getDispatcher();
        helper.assertTrue(dispatcher.findNode(java.util.List.of("bountyhunter", "version")) != null,
                "Common initializer did not register the version command");
        helper.assertTrue(BountyHunter.version().endsWith("+26.3"), "Missing packaged version");
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "bountyhunter version");
        helper.succeed();
    }
}
