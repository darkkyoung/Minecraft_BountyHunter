package com.darkkyoung.bountyhunter.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class GuideClientProbe {
    private GuideClientProbe() {}

    public static void verify(ClientGameTestContext context) {
        var original = context.computeOnClient(client -> HudPreferences.get());
        try {
            context.runOnClient(client -> {
                client.gui.toastManager().clear();
                client.gui.hud.getChat().clearMessages(false);
                for (var entry : GuideCatalog.ENTRIES) {
                    var id = Identifier.parse(entry.id());
                    check(BuiltInRegistries.ITEM.containsKey(id), "Missing 26.4 item icon: " + id);
                    var item = BuiltInRegistries.ITEM.getValue(id);
                    check(entry.quantity() <= new net.minecraft.world.item.ItemStack(item).getMaxStackSize(), "Quantity exceeds stack size: " + id);
                    if (entry.tier().equals("A")) check(entry.quantity() == 1, "A-tier must require one item");
                }
            });
            context.waitTicks(2);
            var bookShot = context.takeScreenshot("bountyhunter-book-hotbar");
            var image = ImageIO.read(bookShot.toFile());
            boolean found = false;
            for (int y = Math.max(0, image.getHeight() - 72); y < image.getHeight(); y++)
                for (int x = image.getWidth() / 2 + 140; x < image.getWidth(); x++)
                    if ((image.getRGB(x, y) & 0xFFFFFF) == 0xFFCB42) found = true;
            check(found, "Yellow field-guide book is absent beside the hotbar");

            context.getInput().pressKey(InputConstants.KEY_B);
            context.waitForScreen(GuideScreen.class);
            context.clickScreenButton("A");
            context.getInput().setCursorPos(2, 2);
            context.waitTicks(2);
            context.takeScreenshot("bountyhunter-field-guide-a");
            context.clickScreenButton("편집");
            context.waitForScreen(HudEditorScreen.class);
            context.clickScreenButton("기본값");
            int w = context.computeOnClient(c -> c.getWindow().getGuiScaledWidth());
            int h = context.computeOnClient(c -> c.getWindow().getGuiScaledHeight());
            double sx = context.computeOnClient(c -> c.getWindow().getScreenWidth() / (double) w);
            double sy = context.computeOnClient(c -> c.getWindow().getScreenHeight() / (double) h);
            var anchor = HudPlacement.DEFAULT.box(w, h);
            drag(context, sx, sy, anchor.x() + 20, anchor.y() + 9,
                    anchor.x() + 20 + 100, anchor.y() + 9 + 30);
            var moved = context.computeOnClient(c -> ((HudEditorScreen) c.gui.screen()).previewBox());
            check(moved.x() > anchor.x() + 45 && moved.y() > anchor.y() + 20, "Mouse did not move preview: " + moved);
            drag(context, sx, sy, moved.right() - 5, moved.bottom() - 5,
                    moved.right() - 55, moved.bottom() - 12);
            context.takeScreenshot("bountyhunter-hud-editor-dragged");
            context.clickScreenButton("저장");
            context.waitForScreen(GuideScreen.class);
            context.runOnClient(client -> {
                var live = HudPreferences.get();
                check(live.horizontal() > 0.7 && live.vertical() > 0.1 && live.scale() < 0.95,
                        "Real mouse move or resize was not committed: " + live);
                var path = FabricLoader.getInstance().getConfigDir().resolve("bountyhunter-hud.properties");
                check(live.equals(HudPreferences.load(path)), "Save did not round-trip");
            });
            context.clickScreenButton("편집");
            context.waitForScreen(HudEditorScreen.class);
            var committed = context.computeOnClient(c -> HudPreferences.get());
            context.clickScreenButton("기본값");
            context.clickScreenButton("취소");
            context.waitForScreen(GuideScreen.class);
            check(committed.equals(context.computeOnClient(c -> HudPreferences.get())), "Cancel changed the HUD");
            context.getInput().pressKey(InputConstants.KEY_B);
            context.waitFor(client -> client.gui.screen() == null);
        } catch (IOException failure) {
            throw new AssertionError(failure);
        } finally {
            context.runOnClient(client -> check(HudPreferences.save(original), "Could not reset gameplay test configuration"));
        }
    }

    private static void drag(ClientGameTestContext context, double sx, double sy, int fromX, int fromY, int toX, int toY) {
        var input = context.getInput();
        input.setCursorPos(fromX * sx, fromY * sy);
        context.waitTicks(2);
        input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        input.setCursorPos(toX * sx, toY * sy);
        context.waitTicks(2);
        input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTick();
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
