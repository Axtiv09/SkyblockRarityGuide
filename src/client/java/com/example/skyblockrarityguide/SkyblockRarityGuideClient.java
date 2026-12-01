package com.example.skyblockrarityguide;

import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

public final class SkyblockRarityGuideClient implements ClientModInitializer {
    public static final String MOD_ID = "skyblockrarityguide";
    private static KeyMapping openGuideKey;

    @Override
    public void onInitializeClient() {
        Identifier categoryId = Identifier.fromNamespaceAndPath(MOD_ID, "controls");
        KeyMapping.Category category = KeyMapping.Category.register(categoryId);
        openGuideKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + MOD_ID + ".open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuideKey.consumeClick()) {
                client.setScreenAndShow(new RarityGuideScreen());
            }
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(MOD_ID, "drop_progress"),
                (graphics, deltaTracker) -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft.player == null) return;

                    List<DropEntry> entries = catalog();
                    int dropped = 0;
                    for (DropEntry entry : entries) {
                        if (entry.dropped) dropped++;
                    }

                    int windowWidth = minecraft.getWindow().getGuiScaledWidth();
                    int x = windowWidth - 140;
                    int y = 8;
                    graphics.fill(x - 3, y - 3, x + 137, y + 29, 0xA0000000);
                    graphics.fill(x - 3, y - 3, x + 137, y - 2, 0xFF555555);
                    graphics.text(minecraft.font, "Drop Tracker", x, y + 2, 0xFFFFFF55, true);
                    graphics.text(minecraft.font, dropped + " / " + entries.size() + " dropped", x, y + 15,
                            dropped == entries.size() ? 0xFF55FF55 : 0xFFFFFFFF, true);
                }
        );

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> detectDropInMessage(message.getString()));
    }

    public static final class DropEntry {
        public final String name;
        public final String source;
        public final String chance;
        public final String rarity;
        public final String category;
        public final String notes;
        public final String location;
        public boolean dropped;

        public DropEntry(String name, String source, String chance, String rarity, String category,
                         String notes, String location, boolean dropped) {
            this.name = name;
            this.source = source;
            this.chance = chance;
            this.rarity = rarity;
            this.category = category;
            this.notes = notes;
            this.location = location;
            this.dropped = dropped;
        }
    }

    private static final class DropJsonEntry {
        String name;
        String source;
        String chance;
        String rarity;
        String category;
        String notes;
        String location;
        boolean dropped;
    }

    private static List<DropEntry> CATALOG;

    public static List<DropEntry> catalog() {
        if (CATALOG == null) {
            try (InputStreamReader reader = new InputStreamReader(
                    SkyblockRarityGuideClient.class.getResourceAsStream("/assets/skyblockrarityguide/drops.json"),
                    StandardCharsets.UTF_8)) {
                DropJsonEntry[] entries = new Gson().fromJson(reader, DropJsonEntry[].class);
                DropEntry[] catalog = Arrays.stream(entries)
                        .map(entry -> new DropEntry(
                                entry.name,
                                entry.source,
                                entry.chance,
                                entry.rarity,
                                entry.category,
                                entry.notes,
                                entry.location,
                                entry.dropped))
                        .toArray(DropEntry[]::new);
                Set<String> savedDropped = loadDroppedState();
                for (DropEntry entry : catalog) {
                    if (savedDropped.contains(entry.name)) entry.dropped = true;
                }
                CATALOG = Collections.unmodifiableList(Arrays.asList(catalog));
            } catch (Exception exception) {
                throw new IllegalStateException("Could not load RNG drop catalog", exception);
            }
        }
        return CATALOG;
    }

    private static Path droppedFile() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config/skyblockrarityguide/dropped.json");
    }

    public static void saveDroppedState() {
        if (CATALOG == null) return;
        Set<String> names = new HashSet<>();
        for (DropEntry entry : CATALOG) {
            if (entry.dropped) names.add(entry.name);
        }
        try {
            Path file = droppedFile();
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                new Gson().toJson(names, writer);
            }
        } catch (Exception ignored) {
        }
    }

    private static Set<String> loadDroppedState() {
        Set<String> names = new HashSet<>();
        try {
            Path file = droppedFile();
            if (Files.isRegularFile(file)) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    String[] saved = new Gson().fromJson(reader, String[].class);
                    if (saved != null) Collections.addAll(names, saved);
                }
            }
        } catch (Exception ignored) {
        }
        return names;
    }

    private static void detectDropInMessage(String message) {
        String normalized = message.toLowerCase().replace("§", "").replace("_", " ").trim();
        boolean rareDropAnnouncement = normalized.startsWith("rare drop!")
                || normalized.startsWith("very rare drop!")
                || normalized.startsWith("crazy rare drop!")
                || normalized.startsWith("pr rare drop!")
                || normalized.startsWith("pet drop!")
                || normalized.contains("pet dropped!")
                || normalized.matches(".*\\b((rare|very rare|crazy rare|pr rare) drop)!.*");
        if (!rareDropAnnouncement) return;

        for (DropEntry entry : catalog()) {
            if (normalized.contains(entry.name.toLowerCase()) && !entry.dropped) {
                entry.dropped = true;
                saveDroppedState();
            }
        }
    }
}
