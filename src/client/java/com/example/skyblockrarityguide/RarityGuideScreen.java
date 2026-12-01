package com.example.skyblockrarityguide;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RarityGuideScreen extends Screen {
    private EditBox search;
    private String query = "";
    private int scroll;
    private String category = "All";
    private String status = "All";
    private boolean rarestFirst;

    private record DisplayRow(String header, SkyblockRarityGuideClient.DropEntry entry) {}

    public RarityGuideScreen() {
        super(Component.literal("RNG Drop Tracker"));
    }

    @Override
    protected void init() {
        int panelLeft = 8;
        int panelRight = width - 8;
        search = new EditBox(font, panelLeft + 224, 34,
                Math.max(50, panelRight - panelLeft - 224), 18,
                Component.literal("Search drops..."));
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
            if (!category.equals("All")
                    && !entry.category.equalsIgnoreCase(category)
                    && !entry.source.equalsIgnoreCase(category)
                    && !entry.location.equalsIgnoreCase(category)) continue;
            if (status.equals("Missing") && entry.dropped) continue;
            if (status.equals("Dropped") && !entry.dropped) continue;
            if (!query.isEmpty()
                    && !entry.name.toLowerCase().contains(query)
                    && !entry.source.toLowerCase().contains(query)
                    && !entry.category.toLowerCase().contains(query)
                    && !entry.location.toLowerCase().contains(query)
                    && !entry.chance.toLowerCase().contains(query)) continue;
            result.add(entry);
        }
        if (rarestFirst) result.sort(Comparator.comparingDouble(RarityGuideScreen::chanceValue));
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

    private static int chanceColor(String chance) {
        double value;
        try {
            String text = chance.toLowerCase().replace("%", "").trim();
            if (text.equals("varies") || text.isEmpty()) value = 100.0;
            else if (text.contains("e-")) {
                String[] parts = text.split("e-");
                value = Double.parseDouble(parts[0]) * Math.pow(10, -Double.parseDouble(parts[1]));
            } else value = Double.parseDouble(text);
        } catch (Exception exception) {
            value = 100.0;
        }
        if (value < 0.01) return 0xFFFF5555;
        if (value < 0.1) return 0xFFFFAA55;
        if (value < 1.0) return 0xFFFFAA00;
        if (value > 10.0) return 0xFF55FF55;
        return 0xFFFFFF55;
    }

    private static List<DisplayRow> sectionRows(List<SkyblockRarityGuideClient.DropEntry> entries) {
        List<DisplayRow> rows = new ArrayList<>();
        String previous = null;
        for (SkyblockRarityGuideClient.DropEntry entry : entries) {
            String section = entry.category + " > " + entry.source;
            if (!section.equals(previous)) {
                rows.add(new DisplayRow(section, null));
                previous = section;
            }
            rows.add(new DisplayRow(null, entry));
        }
        return rows;
    }

    private void drawToolbarButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                   String text, boolean active, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int bg = active ? 0xFF4F6F3A : (hover ? 0xFF3A3A3A : 0xFF242424);
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.fill(x, y, x + w, y + 1, 0xFF777777);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF111111);
        graphics.text(font, text, x + (w - font.width(text)) / 2, y + 5,
                active ? 0xFFFFFF55 : 0xFFCCCCCC, true);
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
        graphics.text(font, "RNG DROP TRACKER", panelLeft + 6, 6, 0xFFFFFF55, true);

        int dropped = 0;
        for (SkyblockRarityGuideClient.DropEntry entry : SkyblockRarityGuideClient.catalog()) {
            if (entry.dropped) dropped++;
        }
        int total = SkyblockRarityGuideClient.catalog().size();
        String totals = dropped + " / " + total + " dropped";
        graphics.text(font, totals, panelRight - font.width(totals) - 8, 6, 0xFFFFFFFF, true);

        graphics.fill(panelLeft, 25, panelRight, 58, 0xFF242424);
        drawToolbarButton(graphics, panelLeft + 8, 32, 52, 22, "All", category.equals("All") && status.equals("All"), mouseX, mouseY);
        drawToolbarButton(graphics, panelLeft + 64, 32, 72, 22, "Missing", status.equals("Missing"), mouseX, mouseY);
        drawToolbarButton(graphics, panelLeft + 140, 32, 76, 22, "Dropped", status.equals("Dropped"), mouseX, mouseY);

        int sidebarWidth = Math.max(118, Math.min(150, width / 5));
        int sidebarLeft = panelLeft + 8;
        int tableLeft = sidebarLeft + sidebarWidth + 10;
        int chanceLeft = panelRight - 82;

        graphics.fill(sidebarLeft - 4, 58, tableLeft - 6, panelBottom - 8, 0xC0121212);
        graphics.fill(tableLeft - 7, 58, tableLeft - 6, panelBottom - 8, 0xFF555555);
        graphics.fill(chanceLeft - 6, 58, chanceLeft - 5, panelBottom - 8, 0xFF555555);

        String[] categories = {"Fishing", "Mining", "Misc", "Slayers", "Dungeons", "Kuudra", "Dyes"};
        int tabY = 68;
        for (String value : categories) {
            int collected = 0;
            int categoryTotal = 0;
            for (SkyblockRarityGuideClient.DropEntry entry : SkyblockRarityGuideClient.catalog()) {
                if (entry.category.equalsIgnoreCase(value)) {
                    categoryTotal++;
                    if (entry.dropped) collected++;
                }
            }
            boolean selected = category.equalsIgnoreCase(value);
            if (selected) graphics.fill(sidebarLeft - 4, tabY - 3, tableLeft - 8, tabY + 13, 0x80394A38);
            graphics.fill(sidebarLeft - 4, tabY - 3, tableLeft - 8, tabY - 2, 0xFF555555);
            graphics.fill(sidebarLeft - 4, tabY + 12, tableLeft - 8, tabY + 13, 0xFF555555);
            graphics.fill(sidebarLeft - 4, tabY - 3, sidebarLeft - 3, tabY + 13, 0xFF555555);
            graphics.text(font, value, sidebarLeft + 4, tabY, selected ? 0xFFFFFFFF : 0xFFBBBBBB, false);
            String count = collected + "/" + categoryTotal;
            graphics.text(font, count, sidebarLeft + sidebarWidth - font.width(count) - 4, tabY,
                    selected ? 0xFFFFFF55 : 0xFF888888, false);
            tabY += 17;
        }

        List<DisplayRow> rows = sectionRows(filtered());
        int top = 62;
        int bottom = panelBottom - 12;
        int rowHeight = 15;
        int visible = Math.max(1, (bottom - top) / rowHeight);
        int maxScroll = Math.max(0, rows.size() - visible);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            DisplayRow row = rows.get(scroll + i);
            int y = top + i * rowHeight;

            if (row.header != null) {
                graphics.fill(tableLeft, y - 1, chanceLeft - 7, y + rowHeight - 1, 0x80202020);
                graphics.text(font, row.header, tableLeft + 8, y + 4, 0xFFFF5555, false);
                continue;
            }

            SkyblockRarityGuideClient.DropEntry entry = row.entry;
            if (i % 2 == 0) graphics.fill(tableLeft, y - 1, chanceLeft - 7, y + rowHeight - 2, 0x22000000);

            int checkSize = 8;
            int checkX = tableLeft + 8;
            int checkY = y + 4;
            graphics.fill(checkX - 1, checkY - 1, checkX + checkSize + 1, checkY + checkSize + 1, 0xFF999999);
            graphics.fill(checkX, checkY, checkX + checkSize, checkY + checkSize, 0xFF050505);
            if (entry.dropped) graphics.fill(checkX + 2, checkY + 2, checkX + 6, checkY + 6, 0xFF55FF55);

            int nameWidth = chanceLeft - checkX - 30;
            String name = entry.name;
            while (font.width(name) > nameWidth && name.length() > 4) name = name.substring(0, name.length() - 1);
            if (!name.equals(entry.name)) name = name.substring(0, Math.max(1, name.length() - 3)) + "...";
            graphics.text(font, name, checkX + 12, y + 4,
                    entry.dropped ? 0xFF55FF55 : 0xFFFF5555, false);
            graphics.text(font, entry.chance, chanceLeft + 8, y + 4, chanceColor(entry.chance), false);
        }

        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int panelBottom = height - 26;
        int top = 62;
        int rowHeight = 15;
        List<DisplayRow> rows = sectionRows(filtered());
        int visible = Math.max(1, (panelBottom - top) / rowHeight);
        int maxScroll = Math.max(0, rows.size() - visible);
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
                    category = "All"; status = "All"; scroll = 0; return true;
                }
                if (mouseX >= panelLeft + 64 && mouseX <= panelLeft + 136) {
                    status = status.equals("Missing") ? "All" : "Missing"; scroll = 0; return true;
                }
                if (mouseX >= panelLeft + 140 && mouseX <= panelLeft + 216) {
                    status = status.equals("Dropped") ? "All" : "Dropped"; scroll = 0; return true;
                }
            }

            int sidebarWidth = Math.max(118, Math.min(150, width / 5));
            int sidebarLeft = panelLeft + 8;
            int tableLeft = sidebarLeft + sidebarWidth + 10;
            String[] categories = {"Fishing", "Mining", "Misc", "Slayers", "Dungeons", "Kuudra", "Dyes"};
            int tabY = 68;
            for (String value : categories) {
                if (mouseX >= sidebarLeft - 4 && mouseX <= tableLeft - 8
                        && mouseY >= tabY - 3 && mouseY <= tabY + 13) {
                    category = category.equalsIgnoreCase(value) ? "All" : value;
                    scroll = 0;
                    return true;
                }
                tabY += 17;
            }

            int top = 62;
            int rowHeight = 15;
            int bottom = height - 26;
            int visible = Math.max(1, (bottom - top) / rowHeight);
            List<DisplayRow> rows = sectionRows(filtered());
            for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
                DisplayRow row = rows.get(scroll + i);
                if (row.entry == null) continue;
                int y = top + i * rowHeight;
                if (mouseY >= y && mouseY <= y + rowHeight - 1
                        && mouseX >= tableLeft + 7 && mouseX <= tableLeft + 19) {
                    row.entry.dropped = !row.entry.dropped;
                    SkyblockRarityGuideClient.saveDroppedState();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreenAndShow(null);
    }
}
