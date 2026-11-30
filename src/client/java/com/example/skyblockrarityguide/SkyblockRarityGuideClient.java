package com.example.skyblockrarityguide;

import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SkyblockRarityGuideClient implements ClientModInitializer {
    public static final String MOD_ID = "skyblockrarityguide";
    private boolean guideHeld;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean down = GLFW.glfwGetKey(client.getWindow().handle(), GLFW.GLFW_KEY_H) == GLFW.GLFW_PRESS;
            if (down && !guideHeld) {
                client.setScreenAndShow(new RarityGuideScreen());
            }
            guideHeld = down;
        });
    }

    public static final class DropEntry {
        public final String name;
        public final String source;
        public final String chance;
        public final String rarity;
        public final String category;
        public final String notes;
        public boolean dropped;

        public DropEntry(String name, String source, String chance, String rarity, String category,
                         String notes, boolean dropped) {
            this.name = name;
            this.source = source;
            this.chance = chance;
            this.rarity = rarity;
            this.category = category;
            this.notes = notes;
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
}
