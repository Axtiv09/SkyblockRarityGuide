package com.example.skyblockrarityguide;

import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.lwjgl.glfw.GLFW;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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
        public final boolean dropped;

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
                CATALOG = Collections.unmodifiableList(Arrays.asList(catalog));
            } catch (Exception exception) {
                throw new IllegalStateException("Could not load RNG drop catalog", exception);
            }
        }
        return CATALOG;
    }
}
