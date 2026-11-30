package com.example.skyblockrarityguide;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class RarityGuideScreen extends Screen {
    private EditBox search;
    private String query = "";
    private int scroll;

    public RarityGuideScreen() {
        super(Component.literal("SkyBlock Rare Drop Index"));
    }

    @Override
    protected void init() {
        search = new EditBox(font, width / 2 - 150, 18, 300, 20, Component.literal("Search"));
        search.setMaxLength(64);
        search.setResponder(value -> {
            query = value.toLowerCase();
            scroll = 0;
        });
        addRenderableWidget(search);

        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
                .bounds(width / 2 - 40, height - 28, 80, 20)
                .build());
    }

    private List<SkyblockRarityGuideClient.DropEntry> filtered() {
        List<SkyblockRarityGuideClient.DropEntry> result = new ArrayList<>();
        for (SkyblockRarityGuideClient.DropEntry entry : SkyblockRarityGuideClient.catalog()) {
            if (query.isEmpty()
                    || entry.name.toLowerCase().contains(query)
                    || entry.source.toLowerCase().contains(query)
                    || entry.category.toLowerCase().contains(query)
                    || entry.rarity.toLowerCase().contains(query)) {
                result.add(entry);
            }
        }
        return result;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        extractMenuBackground(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 7, 0xFFFFFFFF);

        List<SkyblockRarityGuideClient.DropEntry> entries = filtered();
        int top = 48;
        int bottom = height - 36;
        int rowHeight = 38;
        int visible = Math.max(1, (bottom - top) / rowHeight);
        int maxScroll = Math.max(0, entries.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        for (int i = 0; i < visible && scroll + i < entries.size(); i++) {
            SkyblockRarityGuideClient.DropEntry entry = entries.get(scroll + i);
            int y = top + i * rowHeight;
            graphics.fill(width / 2 - 210, y - 2, width / 2 + 210, y + rowHeight - 4, 0x90000000);

            int rarityColor = switch (entry.rarity.toLowerCase()) {
                case "special" -> 0xFF55FFFF;
                case "legendary" -> 0xFFFFAA00;
                case "epic" -> 0xFFAA00AA;
                case "very rare" -> 0xFFFF5555;
                default -> 0xFF55AAFF;
            };

            String collectedMark = entry.dropped ? "✓ " : "";
            graphics.text(font, collectedMark + entry.name, width / 2 - 200, y + 2,
                    entry.dropped ? 0xFF55FF55 : rarityColor, true);
            graphics.text(font, entry.category + " • " + entry.chance, width / 2 + 20, y + 2, 0xFFFFFFFF, true);
            String sourceText = "Source: " + entry.source;
            if (!entry.notes.isBlank()) {
                sourceText += " • " + entry.notes;
            }
            graphics.text(font, sourceText, width / 2 - 200, y + 16, 0xFFCCCCCC, true);
        }

        if (entries.isEmpty()) {
            graphics.centeredText(font, "No matching drops", width / 2, top + 20, 0xFFAAAAAA);
        } else if (maxScroll > 0) {
            String pageText = (scroll + 1) + "-" + Math.min(scroll + visible, entries.size()) + " / " + entries.size();
            graphics.text(font, pageText, width / 2 + 208 - font.width(pageText), height - 48, 0xFFAAAAAA, true);
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreenAndShow(null);
        }
    }
}
