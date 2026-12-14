package com.darkkyoung.bountyhunter.fabric;

import com.darkkyoung.bountyhunter.core.Catalog;
import com.darkkyoung.bountyhunter.core.FullReview;
import java.util.HashMap;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class PlaytestCatalog {
    // Registry presence alone does not guarantee vanilla survival obtainability.
    // Keep this curated set separate from the tunable quantities/tiers/rewards in TSV.
    private static final Set<String> SURVIVAL_ITEMS = Set.of(
            "minecraft:dirt", "minecraft:cobblestone", "minecraft:oak_log", "minecraft:birch_log",
            "minecraft:sand", "minecraft:stick", "minecraft:coal", "minecraft:iron_ingot");

    static Catalog load() { return loadReviewed(true); }
    static Catalog loadPreviousFull() { return loadReviewed(false); }
    private static Catalog loadReviewed(boolean single) {
        if (!minecraftVersion().equals("26.4")) return load(false);
        var entries = new ArrayList<Catalog.Entry>();
        var ranges = new HashMap<String, Catalog.Range>();
        for (var row : FullReview.ROWS) {
            var id = Identifier.parse(row.id());
            if (!BuiltInRegistries.ITEM.containsKey(id)) throw new IllegalStateException("Unknown reviewed item: " + id);
            if (!row.candidate()) continue;
            var item = BuiltInRegistries.ITEM.getValue(id);
            if (item == null || item == Items.AIR || row.id().endsWith("_spawn_egg")) throw new IllegalStateException("Invalid candidate: " + id);
            int stack = new ItemStack(item).getMaxStackSize();
            int min = single ? 1 : Math.min(row.min(), stack), max = single ? 1 : Math.min(row.max(), stack);
            // Distinct weight marker keeps old fixed-quantity saves from matching this catalog.
            entries.add(new Catalog.Entry(row.id(), row.tier(), min, single ? FullReview.singleReward(row.tier()) : FullReview.reward(row.tier()), single ? 101 : 100));
            ranges.put(row.id(), new Catalog.Range(max, row.condition()));
        }
        return new Catalog(entries, ranges);
    }
    static Catalog loadBulk() { return load(false); }
    private static String minecraftVersion() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
    }
    static Catalog loadLegacy() { return load(true); }

    private static Catalog load(boolean legacy) {
        var minecraft = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
        var stream = PlaytestCatalog.class.getResourceAsStream("/bountyhunter/catalog/" + minecraft + (legacy ? "-legacy" : "") + ".tsv");
        if (stream == null) throw new IllegalStateException("Missing Phase 2 bounty catalog");
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            var entries = new ArrayList<Catalog.Entry>();
            int number = 0;
            for (String line; (line = reader.readLine()) != null;) {
                number++;
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                try {
                    String[] f = line.split("\\s+");
                    if (f.length != 5) throw new IllegalArgumentException("Expected five columns");
                    var entry = new Catalog.Entry(f[0], f[1], Integer.parseInt(f[2]),
                            Long.parseLong(f[3]), Integer.parseInt(f[4]));
                    var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.itemId()));
                    if (!SURVIVAL_ITEMS.contains(entry.itemId()) || item == null || item == Items.AIR
                            || entry.quantity() > new ItemStack(item).getMaxStackSize())
                        throw new IllegalArgumentException("Unsupported survival item or stack size: " + f[0]);
                    entries.add(entry);
                } catch (IllegalArgumentException e) {
                    throw new IllegalStateException("Invalid bounty catalog at line " + number, e);
                }
            }
            return new Catalog(entries);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read Phase 2 bounty catalog", e);
        }
    }
}
