package com.example.skyblockrarityguide;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class SkyblockRarityGuideClient implements ClientModInitializer {
    public static final String MOD_ID = "skyblockrarityguide";
    private static KeyMapping openGuideKey;

    @Override
    public void onInitializeClient() {
        Identifier categoryId = Identifier.fromNamespaceAndPath(MOD_ID, "controls");
        KeyMapping.Category category = KeyMapping.Category.register(categoryId);

        openGuideKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key." + MOD_ID + ".open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuideKey.consumeClick()) {
                Minecraft minecraft = client;
                if (minecraft.screen == null) {
                    minecraft.setScreenAndShow(new RarityGuideScreen());
                }
            }
        });
    }

    public static final class DropEntry {
        public final String name;
        public final String source;
        public final String chance;
        public final String rarity;
        public final String category;

        public DropEntry(String name, String source, String chance, String rarity, String category) {
            this.name = name;
            this.source = source;
            this.chance = chance;
            this.rarity = rarity;
            this.category = category;
        }
    }

    public static List<DropEntry> catalog() {
        return List.of(
                new DropEntry("Pet Skin: Ender Dragon", "Rare cosmetic", "Varies", "Very Rare", "Cosmetic"),
                new DropEntry("Giant's Sword", "The Watcher / Catacombs", "~1 in 1,000", "Rare", "Dungeon"),
                new DropEntry("Necron's Handle", "Necron (Master Mode)", "~1 in 75", "Legendary", "Dungeon"),
                new DropEntry("Dark Claymore", "Atonement / Dark Auction", "Limited", "Legendary", "Weapon"),
                new DropEntry("Wishing Compass", "Crystal Hollows treasure", "Rare loot", "Rare", "Tool"),
                new DropEntry("Jaderald", "Crystal Hollows Crystal Nucleus", "Exchange", "Rare", "Crystal"),
                new DropEntry("Rock Gemstone", "Crystal Hollows", "Rare mining drop", "Rare", "Gemstone"),
                new DropEntry("Divan's Fragment", "Crystal Hollows mining", "Rare mining drop", "Legendary", "Mining"),
                new DropEntry("Precursor Gear", "Lost Precursor City", "Rare loot", "Rare", "Mining"),
                new DropEntry("Precious Pearl", "Crystal Hollows", "Low chance", "Rare", "Crystal"),
                new DropEntry("Wither Skull", "Wither skeleton variants", "Low chance", "Rare", "Slayer"),
                new DropEntry("Judgement Core", "Rift / Timechamber", "Special", "Legendary", "Rift"),
                new DropEntry("Warden Heart", "Infernal Vampire", "Rare loot", "Legendary", "Rift"),
                new DropEntry("Golden Tooth", "Golden Goblin", "Low chance", "Legendary", "Mining"),
                new DropEntry("Lucky Clover Core", "The Garden", "Rare", "Legendary", "Farming"),
                new DropEntry("Enchanted Golden Egg", "Jacob's Contest", "Drop/upgrade", "Epic", "Farming"),
                new DropEntry("Kuudra Key", "Kuudra runs", "Tier-dependent", "Rare", "Kuudra"),
                new DropEntry("Kuudra Mandible", "Kuudra", "Run reward", "Rare", "Kuudra"),
                new DropEntry("Attribute Shard", "Kuudra / Aatrox", "Varies", "Rare", "Attribute"),
                new DropEntry("Ragnarock Axe", "Burning M1", "Drop / craft", "Legendary", "Weapon"),
                new DropEntry("Soul Eater", "Master Mode 7 reward", "Rare", "Legendary", "Dungeon"),
                new DropEntry("Reaper Mask", "Reaper Mask crafting", "Crafted", "Legendary", "Armor"),
                new DropEntry("Phoenix Pet", "Phoenix Egg", "Uncommon cosmetic", "Rare", "Pet"),
                new DropEntry("Jerry-chine Gun", "Jerry's Workshop", "Event reward", "Special", "Weapon"),
                new DropEntry("Spirit Bow", "Thorn", "~1 in 3", "Legendary", "Dungeon"),
                new DropEntry("Fel Pearl", "Livid / F5 dungeon", "Drop", "Epic", "Dungeon"),
                new DropEntry("Adapted Soul", "Rift", "Rare", "Epic", "Rift"),
                new DropEntry("Dante's Mask", "Mayor Dante event", "Limited", "Special", "Event")
        );
    }
}
