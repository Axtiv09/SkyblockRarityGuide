package com.example.skyblockrarityguide;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RarityGuideScreen extends Screen {
    private static final int[] CATEGORY_COLORS = {
            0xFF55FFFF, 0xFFFFFF55, 0xFFFF55FF, 0xFF55AAFF, 0xFFAA55FF, 0xFFFFAA00
    };

    private EditBox search;
    private String query = "";
    private int scroll;
    private String category = "All";
    private String status = "All";
    private boolean rarestFirst;

    public RarityGuideScreen() {
        super(Component.literal("RNG Drop Tracker - Manual Check Off"));
    }

    @Override
    protected void init() {
        int panelWidth = width - 16;
        int panelLeft = 8;
        int panelRight = width - 8;
        int panelTop = 24;
        int panelBottom = height - 8;

        search = new EditBox(font, panelLeft + 132, 38, Math.min(340, panelWidth - 480), 18, Component.literal("Search drops..."));
        search.setMaxLength(64);
        search.setResponder(value -> {
            query = value.toLowerCase();
            scroll = 0;
        });
        addRenderableWidget(search);
    }

    private List<SkyblockRarityGuideClient.DropEntry> filtered() {
        List<SkyblockRarityGuideClient.DropEntry> result = new ArrayList<>();
        for (SkyblockRarityGuideClient.DropEntry entry : SkyblockRarityGuideClient.catalog()) {
            if (!category.equals("All") && !entry.category.equalsIgnoreCase(category)) continue;
            if (status.equals("Missing") && entry.dropped) continue;
            if (status.equals("Dropped") && !entry.dropped) continue;
            if (!query.isEmpty() && !entry.name.toLowerCase().contains(query)
                    && !entry.source.toLowerCase().contains(query)
                    && !entry.category.toLowerCase().contains(query)
                    && !entry.chance.toLowerCase().contains(query)) continue;
            result.add(entry);
        }
        if (rarestFirst) {
            result.sort(Comparator.comparingDouble(RarityGuideScreen::chanceValue));
        }
        return result;
    }

    private static double chanceValue(SkyblockRarityGuideClient.DropEntry entry) {
        try {
            String value = entry.chance.toLowerCase().replace("%", "").trim();
            if (value.equals("varies") || value.isEmpty()) return 100.0;
            if (value.contains("e-")) {
                String[] parts = value.split("e-");
                return Double.parseDouble(parts[0]) * Math.pow(10, -Double.parseDouble(parts[1]));
            }
            return Double.parseDouble(value);
        } catch (Exception exception) {
            return 100.0;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xA0000000);

        int panelLeft = 8;
        int panelRight = width - 8;
        int panelTop = 24;
        int panelBottom = height - 8;

        graphics.fill(panelLeft - 1, panelTop - 1, panelRight + 1, panelBottom + 1, 0xFF171717);
        graphics.fill(panelLeft, panelTop, panelRight, panelBottom, 0xE0141414);

        graphics.fill(panelLeft, 0, panelRight, 21, 0xFF303030);
        graphics.fill(panelLeft, 21, panelRight, 22, 0xFF111111);

        graphics.text(font, "RNG DROP TRACKER", panelLeft + 6, 6, 0xFFFFFF55, true);
        String moveText = "Move / resize HUD";
        graphics.text(font, moveText, panelLeft + 150, 6, 0xFF777777, true);

        int dropped = 0;
        for (SkyblockRarityGuideClient.DropEntry entry : SkyblockRarityGuideClient.catalog()) {
            if (entry.dropped) dropped++;
        }
        int total = SkyblockRarityGuideClient.catalog().size();
        String totals = dropped + " / " + total + " dropped";
        graphics.text(font, totals, panelRight - font.width(totals) - 8, 6, 0xFFFFFFFF, true);
        String percent = String.format("%.1f%%", dropped * 100.0 / total);
        graphics.text(font, percent, panelRight - font.width(percent) - 8, 16, 0xFF55FF55, true);

        graphics.fill(panelLeft, 25, panelRight, 92, 0xFF242424);
        search.setPosition(panelLeft + 224, 34);
        search.setWidth(Math.min(360, Math.max(180, panelRight - panelLeft - 520)));

        drawToolbarButton(graphics, panelLeft + 8, 32, 52, 22, "All", category.equals("All") && status.equals("All"), mouseX, mouseY);
        drawToolbarButton(graphics, panelLeft + 64, 32, 72, 22, "Missing", status.equals("Missing"), mouseX, mouseY);
        drawToolbarButton(graphics, panelLeft + 140, 32, 76, 22, "Dropped", status.equals("Dropped"), mouseX, mouseY);

        int sortX = panelRight - 116;
        drawToolbarButton(graphics, sortX, 32, 108, 22, "Rarest first", rarestFirst, mouseX, mouseY);

        String[] categories = {"Fishing", "Mining", "Misc", "Slayers", "Dungeons", "Kuudra"};
        int categoryX = panelLeft + 8;
        int categoryY = 62;
        for (String value : categories) {
            int categoryWidth = font.width(value) + 24;
            drawToolbarButton(graphics, categoryX, categoryY, categoryWidth, 22, value,
                    category.equalsIgnoreCase(value), mouseX, mouseY);
            categoryX += categoryWidth + 4;
        }

        List<SkyblockRarityGuideClient.DropEntry> entries = filtered();
        int top = 96;
        int bottom = panelBottom - 12;
        int rowHeight = 24;
        int visible = Math.max(1, (bottom - top) / rowHeight);
        int maxScroll = Math.max(0, entries.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        for (int i = 0; i < visible && scroll + i < entries.size(); i++) {
            SkyblockRarityGuideClient.DropEntry entry = entries.get(scroll + i);
            int y = top + i * rowHeight;
            if (i % 2 == 0) graphics.fill(panelLeft + 4, y - 1, panelRight - 4, y + rowHeight - 2, 0x22000000);

            int checkSize = 12;
            int checkX = panelLeft + 14;
            int checkY = y + 5;
            graphics.fill(checkX - 1, checkY - 1, checkX + checkSize + 1, checkY + checkSize + 1, 0xFFAAAAAA);
            graphics.fill(checkX, checkY, checkX + checkSize, checkY + checkSize, 0xFF050505);
            if (entry.dropped) {
                graphics.fill(checkX + 3, checkY + 3, checkX + 9, checkY + 9, 0xFF55FF55);
            }

            int nameX = checkX + 22;
            graphics.text(font, entry.name, nameX, y + 7, entry.dropped ? 0xFF55FF55 : 0xFFFF5555, true);

            String sourceText = entry.location.isBlank() ? entry.category + " > " + entry.source
                    : entry.location + " > " + entry.source;
            int sourceX = panelRight - 260;
            graphics.text(font, sourceText, sourceX, y + 7, 0xFF888888, true);

            graphics.text(font, entry.chance, panelRight - 82, y + 7, chanceColor(entry.chance), true);
        }

        if (entries.isEmpty()) {
            graphics.centeredText(font, "No matching drops", width / 2, top + 35, 0xFFAAAAAA);
        }

        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void drawToolbarButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                   String text, boolean active, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = active ? 0xFF4F6F3A : (hover ? 0xFF3A3A3A : 0xFF242424);
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.fill(x, y, x + w, y + 1, 0xFF777777);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF111111);
        graphics.text(font, text, x + (w - font.width(text)) / 2, y + 5, active ? 0xFFFFFF55 : 0xFFCCCCCC, true);
    }

    private static int chanceColor(String chance) {
        double value = chanceValueText(chance);
        if (value < 0.01) return 0xFFFF5555;
        if (value < 0.1) return 0xFFFFAA55;
        if (value < 1.0) return 0xFFFFAA00;
        if (value > 10.0) return 0xFF55FF55;
        return 0xFFFFFF55;
    }

    private static double chanceValueText(String chance) {
        try {
            String value = chance.toLowerCase().replace("%", "").trim();
            if (value.contains("e-")) {
                String[] parts = value.split("e-");
                return Double.parseDouble(parts[0]) * Math.pow(10, -Double.parseDouble(parts[1]));
            }
            return Double.parseDouble(value);
        } catch (Exception exception) {
            return 100.0;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int panelBottom = height - 26;
        int top = 96;
        int rowHeight = 24;
        int visible = Math.max(1, (panelBottom - top) / rowHeight);
        List<SkyblockRarityGuideClient.DropEntry> entries = filtered();
        int maxScroll = Math.max(0, entries.size() - visible);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(verticalAmount) * 3));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        int panelLeft = 8;
        int panelRight = width - 8;

        if (button == 0) {
            if (mouseY >= 32 && mouseY <= 54) {
                if (mouseX >= panelLeft + 8 && mouseX <= panelLeft + 60) {
                    category = "All";
                    status = "All";
                    scroll = 0;
                    return true;
                }
                if (mouseX >= panelLeft + 64 && mouseX <= panelLeft + 136) {
                    status = status.equals("Missing") ? "All" : "Missing";
                    scroll = 0;
                    return true;
                }
                if (mouseX >= panelLeft + 140 && mouseX <= panelLeft + 216) {
                    status = status.equals("Dropped") ? "All" : "Dropped";
                    scroll = 0;
                    return true;
                }
                if (mouseX >= panelRight - 116 && mouseX <= panelRight - 8) {
                    rarestFirst = !rarestFirst;
                    scroll = 0;
                    return true;
                }
            }

            if (mouseY >= 62 && mouseY <= 84) {
                String[] categories = {"Fishing", "Mining", "Misc", "Slayers", "Dungeons", "Kuudra"};
                int categoryX = panelLeft + 8;
                for (String value : categories) {
                    int categoryWidth = font.width(value) + 24;
                    if (mouseX >= categoryX && mouseX <= categoryX + categoryWidth) {
                        category = category.equalsIgnoreCase(value) ? "All" : value;
                        scroll = 0;
                        return true;
                    }
                    categoryX += categoryWidth + 4;
                }
            }

            int top = 96;
            int rowHeight = 24;
            int bottom = height - 26;
            int visible = Math.max(1, (bottom - top) / rowHeight);
            List<SkyblockRarityGuideClient.DropEntry> entries = filtered();
            for (int i = 0; i < visible && scroll + i < entries.size(); i++) {
                int y = top + i * rowHeight;
                if (mouseY >= y && mouseY <= y + rowHeight - 1
                        && mouseX >= panelLeft + 8 && mouseX <= panelLeft + 32) {
                    entries.get(scroll + i).dropped = !entries.get(scroll + i).dropped;
                    SkyblockRarityGuideClient.saveDroppedState();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreenAndShow(null);
        }
    }
}
