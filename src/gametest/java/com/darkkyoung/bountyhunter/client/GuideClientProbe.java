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
        var original = context.computeOnClient(client -> HudPreferences.layout());
        try {
            context.runOnClient(client -> {
                check(BountyHud.posterRequirement(1, false).isEmpty(), "Single-item poster must not print ×1");
                check(BountyHud.posterRequirement(3, false).equals("×3"), "Legacy quantity must stay visible");
                check(BountyHud.posterRequirement(1, true).equals("✓ 완료"), "Completion label must stay visible");
                client.gui.toastManager().clear();
                client.gui.hud.getChat().clearMessages(false);
                for (var entry : GuideCatalog.ENTRIES) {
                    var id = Identifier.parse(entry.id());
                    check(BuiltInRegistries.ITEM.containsKey(id), "Missing 26.4 item icon: " + id);
                    var item = BuiltInRegistries.ITEM.getValue(id);
                    check(entry.maximum() >= entry.quantity(), "Invalid reviewed range: " + id);
                    if (entry.tier().equals("A")) check(entry.quantity() == 1, "A-tier must require one item");
                }
            });
            context.waitTicks(2);
            var bookShot = context.takeScreenshot("bountyhunter-book-hotbar");
            var image = ImageIO.read(bookShot.toFile());
            var shortcuts = context.computeOnClient(c -> BountyHud.bookBox(c, HudPreferences.layout().book(),
                    c.getWindow().getGuiScaledWidth(), c.getWindow().getGuiScaledHeight(), false));
            int gw = context.computeOnClient(c -> c.getWindow().getGuiScaledWidth());
            int gh = context.computeOnClient(c -> c.getWindow().getGuiScaledHeight());
            check(shortcuts.width() >= shortcuts.height() * 3 && shortcuts.right() <= gw,
                    "Three shortcut slots must fit beside the hotbar");
            // Measure each sprite independently. Screenshot pixels may differ from logical window pixels.
            double px = image.getWidth() / (double)gw, py = image.getHeight() / (double)gh;
            for (int slot=0; slot<3; slot++) {
                int warm=0, ivory=0;
                for (int dy=3;dy<16;dy++) for (int dx=3;dx<16;dx++) {
                    int sx=(int)((shortcuts.x()+(22*slot+dx)*shortcuts.scale())*px);
                    int sy=(int)((shortcuts.y()+dy*shortcuts.scale())*py);
                    int rgb=image.getRGB(sx,sy), red=(rgb>>16)&255, green=(rgb>>8)&255, blue=rgb&255;
                    if(red>90 && red-green>14 && green-blue>9) warm++;
                    if(red>200 && green>190 && blue>150) ivory++;
                }
                check(warm>=4 && (slot!=2 || ivory>=6), "Missing shortcut art " + slot + ": " + warm + "/" + ivory + " " + shortcuts);
            }

            context.getInput().pressKey(InputConstants.KEY_B);
            context.waitForScreen(GuideScreen.class);
            context.getInput().setCursorPos(2, 2);
            context.waitTicks(2);
            var guide = ImageIO.read(context.takeScreenshot("bountyhunter-field-guide-ledger").toFile());
            double scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
            int guiW = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
            int guiH = context.computeOnClient(client -> client.getWindow().getGuiScaledHeight());
            var guideScreen = context.computeOnClient(c -> (GuideScreen) c.gui.screen());
            int x = guideScreen.headerX(), y = guideScreen.headerY(), wHeader = guideScreen.headerWidth();
            check(GuideScreen.HEADER_HEIGHT <= 28 && guideScreen.scrollbarY() - y < 70,
                    "Guide header must stay compact");
            int warmPixels = 0;
            var shades = new java.util.HashSet<Integer>();
            for (int sy = (int) ((y + 2) * scale); sy < (y + 19) * scale; sy++) {
                for (int sx = (int) ((x + wHeader / 2) * scale); sx < (x + wHeader - 30) * scale; sx++) {
                    int rgb = guide.getRGB(sx, sy);
                    int red = (rgb >> 16) & 255, green = (rgb >> 8) & 255, blue = rgb & 255;
                    if (red - green >= 15 && green - blue >= 8) warmPixels++;
                    shades.add(rgb);
                }
            }
            check(warmPixels >= 40 && shades.size() >= 12, "Missing western guide panorama");
            double clickSx = context.computeOnClient(c -> c.getWindow().getScreenWidth() / (double) guiW);
            double clickSy = context.computeOnClient(c -> c.getWindow().getScreenHeight() / (double) guiH);
            context.runOnClient(client -> {
                var nativeOrder = net.minecraft.world.item.CreativeModeTabs.searchTab().getDisplayItems().stream()
                        .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).distinct()
                        .filter(guideScreen.visibleIds()::contains).limit(12).toList();
                check(nativeOrder.size() == 12 && guideScreen.visibleIds().subList(0, 12).equals(nativeOrder),
                        "Guide must follow vanilla creative search order");
            });
            int scrollX = guideScreen.scrollbarX() + 1, scrollY = guideScreen.scrollbarY();
            drag(context, clickSx, clickSy, scrollX, scrollY + 3, scrollX, scrollY + guideScreen.scrollbarHeight() - 4);
            check(context.computeOnClient(c -> guideScreen.firstVisibleRow()) > 10, "Thin scrollbar could not be dragged");
            context.getInput().pressKey(InputConstants.KEY_HOME);
            check(context.computeOnClient(c -> guideScreen.firstVisibleRow()) == 0, "Home did not reset guide scroll");
            context.takeScreenshot("bountyhunter-field-guide-tier-scroll");
            context.runOnClient(client -> {
                var field = (net.minecraft.client.gui.components.EditBox) guideScreen.children().stream()
                        .filter(net.minecraft.client.gui.components.EditBox.class::isInstance).findFirst().orElseThrow();
                field.setValue("oak log");
                check(guideScreen.visibleIds().contains("minecraft:oak_log") && !guideScreen.visibleIds().contains("minecraft:dirt"),
                        "Name and registry search did not filter the grid");
                field.setValue("");
            });
            context.clickScreenButton("A");
            context.getInput().setCursorPos(2, 2);
            context.waitTicks(2);
            context.takeScreenshot("bountyhunter-field-guide-a");
            context.runOnClient(client -> check(client.gui.screen().children().stream().noneMatch(widget ->
                    widget instanceof net.minecraft.client.gui.components.Button b &&
                    java.util.Set.of("상점", "UI 편집").contains(b.getMessage().getString())), "Obsolete guide actions"));
            context.getInput().pressKey(InputConstants.KEY_B);
            context.waitFor(client -> client.gui.screen() == null);
            context.getInput().pressKey(InputConstants.KEY_U);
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
            context.clickScreenButton("대상: 현상금");
            var rankBefore = context.computeOnClient(c -> ((HudEditorScreen) c.gui.screen()).rankBox());
            drag(context, sx, sy, rankBefore.x() + 5, rankBefore.y() + 14,
                    rankBefore.x() + 42, rankBefore.y() + 14);
            context.clickScreenButton("−");
            var rankAfter = context.computeOnClient(c -> ((HudEditorScreen) c.gui.screen()).rankBox());
            check(rankAfter.x() > rankBefore.x() + 10 && rankAfter.scale() < rankBefore.scale(),
                    "Rank HUD did not move and resize independently");
            context.clickScreenButton("대상: 순위표");
            var remoteBefore=context.computeOnClient(c->((HudEditorScreen)c.gui.screen()).remoteBox());
            drag(context,sx,sy,remoteBefore.x()+12,remoteBefore.y()+7,remoteBefore.x()+12,10);
            var remoteAfter=context.computeOnClient(c->((HudEditorScreen)c.gui.screen()).remoteBox());
            check(remoteAfter.y()<remoteBefore.y()-20,"Remote did not move independently");
            context.clickScreenButton("접기");
            check(context.computeOnClient(c->((HudEditorScreen)c.gui.screen()).remoteBox().height())==18,"Remote did not collapse");
            context.clickScreenButton("펼치기");
            var timer=context.computeOnClient(c->((HudEditorScreen)c.gui.screen()).previewBox());
            drag(context,sx,sy,timer.x()+20,timer.y()+5,timer.x()+20,h-2);
            var movedTimer=context.computeOnClient(c->((HudEditorScreen)c.gui.screen()).previewBox());
            check(movedTimer.bottom()>=h-2,"Timer cannot reach bottom");
            context.clickScreenButton("대상: 타이머");
            var book = context.computeOnClient(c -> ((HudEditorScreen)c.gui.screen()).previewBox());
            drag(context, sx, sy, book.x()+3, book.y()+3, book.x()+3, book.y()-35);
            book = context.computeOnClient(c -> ((HudEditorScreen)c.gui.screen()).previewBox());
            drag(context, sx, sy, book.x()+3, book.y()+3, book.x()+10, h-3);
            var movedBook = context.computeOnClient(c -> ((HudEditorScreen)c.gui.screen()).previewBox());
            check(movedBook.bottom() >= h-3, "Book cannot reach actual hotbar level");
            context.takeScreenshot("bountyhunter-hud-editor-dragged");
            context.clickScreenButton("저장");
            context.waitFor(client -> client.gui.screen() == null);
            context.runOnClient(client -> {
                var live = HudPreferences.get();
                check(live.horizontal() > 0.7 && live.vertical() > 0.1 && live.scale() < 0.95,
                        "Real mouse move or resize was not committed: " + live);
                var path = FabricLoader.getInstance().getConfigDir().resolve("bountyhunter-hud.properties");
                check(HudPreferences.layout().equals(HudPreferences.loadLayout(path)), "Both placements did not round-trip");
                check(HudPreferences.layout().timer().fullScreen() && HudPreferences.layout().timer().vertical()>0.98,"Timer bottom was not saved");
                check(HudPreferences.layout().remote().vertical()<0.1,"Remote position not saved");
                check(HudPreferences.layout().rankings().horizontal() > 0 && HudPreferences.layout().rankings().scale() < 0.9,
                        "Rank preferences did not save");
            });
            context.getInput().pressKey(InputConstants.KEY_U);
            context.waitForScreen(HudEditorScreen.class);
            var committed = context.computeOnClient(c -> HudPreferences.get());
            context.clickScreenButton("기본값");
            context.clickScreenButton("취소");
            context.waitFor(client -> client.gui.screen() == null);
            check(committed.equals(context.computeOnClient(c -> HudPreferences.get())), "Cancel changed the HUD");
        } catch (IOException failure) {
            throw new AssertionError(failure);
        } finally {
            context.runOnClient(client -> check(HudPreferences.save(original), "Could not reset gameplay test configuration"));
        }
    }

    public static void verifyAcceptance(ClientGameTestContext context, String id) {
        context.runOnClient(client -> {
            var visual = BountyClient.submission(0);
            check(visual != null && visual.completed().itemId().equals(id), "Confirmed slot lost its original paper");
            check(BountyClient.submission(1) == null && BountyClient.submission(2) == null,
                    "Other slots started a submission animation");
        });
    }

    public static void waitForFlight(ClientGameTestContext context) {
        context.waitFor(client -> BountyClient.submission(0) != null
                && BountyClient.submission(0).age() >= BountyClient.CONFIRM_HOLD + 3, 50);
    }

    public static void waitForAcceptanceDone(ClientGameTestContext context) {
        context.waitFor(client -> BountyClient.submission(0) == null, 50);
    }

    public static void openShop(ClientGameTestContext context) {
        context.getInput().pressKey(InputConstants.KEY_B);
        context.waitForScreen(GuideScreen.class);
        context.runOnClient(client -> {
            var screen = (GuideScreen)client.gui.screen();
            var expected = BountyClient.snapshot().slots().stream().map(v -> v.itemId()).toList();
            check(screen.visibleIds().subList(0, expected.size()).equals(expected), "Active bounties must appear first");
        });
        context.getInput().pressKey(InputConstants.KEY_B);
        context.waitFor(client -> client.gui.screen() == null);
        openShopDirect(context);
    }

    public static void verifyLuckyOffer(ClientGameTestContext context) {
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(2);
        var shop = context.computeOnClient(c -> (BountyShopScreen) c.gui.screen());
        context.runOnClient(c -> {
            check(BountyHud.missDetail().equals("1,000 블록 범위 내 없음"), "Compass miss text");
            check(shop.layoutFits(), "Shop content overlaps header or bottom padding");
            var button = shop.luckyButton();
            check(button.active && button.getMessage().getString().equals("10 G"), "Missing fourth 10 G shop offer");
            check(button.getY() >= 0 && button.getY() + button.getHeight() <= c.getWindow().getGuiScaledHeight(),
                    "Fourth offer clipped");
        });
        try {
            var shot = ImageIO.read(context.takeScreenshot("bountyhunter-shop-lucky").toFile());
            int gw = context.computeOnClient(c -> c.getWindow().getGuiScaledWidth());
            int gh = context.computeOnClient(c -> c.getWindow().getGuiScaledHeight());
            int x = shop.luckyIconX(), y = shop.luckyIconY();
            boolean warm = false, cool = false, white = false;
            for (int dy = 2; dy < 14; dy++) for (int dx = 2; dx < 14; dx++) {
                int rgb = shot.getRGB((int)((x + dx + 0.5) * shot.getWidth() / gw),
                        (int)((y + dy + 0.5) * shot.getHeight() / gh));
                int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
                warm |= r > 180 && r > b + 45;
                cool |= b > 150 && b > r + 25;
                white |= r > 235 && g > 230 && b > 210;
            }
            check(warm && cool && white, "Rainbow question badge not rendered in the fourth shop row");
        } catch (IOException e) { throw new AssertionError(e); }
    }

    public static void openShopDirect(ClientGameTestContext context) {
        context.getInput().pressKey(InputConstants.KEY_N);
        context.waitForScreen(BountyShopScreen.class);
    }

    public static void waitForLucky(ClientGameTestContext context) {
        context.waitForScreen(LuckyRouletteScreen.class);
        context.takeScreenshot("bountyhunter-lucky-spinning");
        context.waitFor(client->client.gui.screen() instanceof LuckyRouletteScreen screen && screen.resultReady(),300);
    }

    public static void verifyRefresh(ClientGameTestContext context, String oldId) {
        context.runOnClient(client -> {
            var animation = BountyClient.submission(1);
            check(animation != null && animation.refresh() && animation.completed().itemId().equals(oldId),
                    "Refresh should animate the old poster only");
        });
    }

    public static void selectShopSlot(ClientGameTestContext context, int slot) {
        var message = context.computeOnClient(client -> ((BountyShopScreen) client.gui.screen()).targetButton(slot)
                .getMessage().getString());
        context.clickScreenButton(message);
    }

    public static void waitForReceipt(ClientGameTestContext context, String text) {
        context.waitFor(client -> BountyClient.receipt != null && BountyClient.receiptTicks > 0
                && BountyClient.receipt.text().contains(text), 900);
    }

    public static void waitForCompass(ClientGameTestContext context) {
        context.waitFor(client -> TrackingCompass.visible(), 140);
    }

    public static void verifyTierSave(ClientGameTestContext context) {
        context.waitForScreen(GuideScreen.class);
        var screen = context.computeOnClient(client -> (GuideScreen) client.gui.screen());
        context.runOnClient(client -> {
            var field = (net.minecraft.client.gui.components.EditBox) screen.children().stream()
                    .filter(net.minecraft.client.gui.components.EditBox.class::isInstance).findFirst().orElseThrow();
            field.setValue("minecraft:dirt");
            check(screen.visibleIds().getFirst().equals("minecraft:dirt"), "Exact item search did not select dirt first");
        });
        double sx = context.computeOnClient(c -> c.getWindow().getScreenWidth() / (double) c.getWindow().getGuiScaledWidth());
        double sy = context.computeOnClient(c -> c.getWindow().getScreenHeight() / (double) c.getWindow().getGuiScaledHeight());
        drag(context, sx, sy, screen.firstSlotX(), screen.scrollbarY() + 2, screen.firstSlotX(), screen.scrollbarY() + 2);
        // Two buttons labeled B exist in the editor; use the action on its lower row.
        var bounds = context.computeOnClient(c -> screen.children().stream()
                .filter(net.minecraft.client.gui.components.Button.class::isInstance)
                .map(net.minecraft.client.gui.components.Button.class::cast)
                .filter(button -> button.getMessage().getString().equals("B"))
                .max(java.util.Comparator.comparingInt(net.minecraft.client.gui.components.Button::getY)).orElseThrow());
        int x = bounds.getX() + bounds.getWidth() / 2, y = bounds.getY() + 7;
        drag(context, sx, sy, x, y, x, y);
        context.clickScreenButton("저장");
        context.waitFor(client -> GuideCatalog.entries().stream().anyMatch(entry ->
                entry.id().equals("minecraft:dirt") && entry.tier().equals("B")), 100);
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
