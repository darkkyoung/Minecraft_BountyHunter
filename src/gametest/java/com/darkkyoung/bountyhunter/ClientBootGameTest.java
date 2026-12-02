package com.darkkyoung.bountyhunter;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

public final class ClientBootGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.runOnClient(client -> {
                if (client.player == null || client.player.connection.getCommands().findNode(
                        java.util.List.of("bountyhunter", "version")) == null)
                    throw new AssertionError("Version command not synchronized to the joined client");
                client.player.connection.sendCommand("bountyhunter version");
            });
            context.waitTicks(10);
            context.takeScreenshot("bountyhunter-first-boot");
        }
    }
}
