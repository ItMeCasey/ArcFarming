package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Resource;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.SideConfig;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The tabs of a machine screen and everything behind them but the first: Side Config (with a sub tab per capability),
 * Area where the machine has one, and Settings. Coordinates are relative to the screen panel.
 */
final class SettingsPages {
    enum Page {
        MACHINE, SIDES, AREA, SETTINGS
    }

    private static final int TABS_TOP = 17;
    private static final int TABS_HEIGHT = 15;
    private static final int TOP = TABS_TOP + TABS_HEIGHT + 6;
    private static final int COLUMN = 132;
    private static final int ROW = 20;
    private static final int SWITCH_WIDTH = 22;

    private record Toggle(String key, BooleanSupplier on, int button) {
    }

    private final MachineMenu menu;
    private final IntConsumer send;
    private final SideConfig sides;
    private final List<Resource> resources;
    private final List<Page> pages = new ArrayList<>();
    private final List<Toggle> toggles;
    private final int width;
    private Page page = Page.MACHINE;
    private int resource;

    SettingsPages(MachineMenu menu, IntConsumer send, Supplier<Direction> front) {
        this.menu = menu;
        this.send = send;
        this.width = MachineMenu.width(menu.kind);
        resources = Arrays.stream(Resource.values()).filter(r -> r.appliesTo(menu.kind)).toList();
        boolean area = menu.kind.area != Rules.Area.NONE;
        pages.add(Page.MACHINE);
        pages.add(Page.SIDES);
        if (area) {
            pages.add(Page.AREA);
        }
        pages.add(Page.SETTINGS);
        this.sides = new SideConfig(new SideConfig.Model() {
            private Resource selected() {
                return resources.get(resource);
            }

            @Override
            public List<Glyph> tabs() {
                return resources.stream().map(r -> switch (r) {
                    case ITEMS -> Glyph.ITEMS;
                    case ENERGY -> Glyph.ENERGY;
                    case FLUID -> Glyph.FLUID;
                }).toList();
            }

            @Override
            public int tab() {
                return resource;
            }

            @Override
            public void selectTab(int tab) {
                resource = tab;
            }

            @Override
            public FaceState state(FaceLabel face) {
                return menu.state(selected(), MachineMenu.direction(face, front.get()));
            }

            @Override
            public ItemStack neighbor(FaceLabel face) {
                var level = Minecraft.getInstance().level;
                return new ItemStack(level.getBlockState(menu.pos.relative(MachineMenu.direction(face, front.get()))).getBlock());
            }

            @Override
            public void cycle(FaceLabel face, boolean backwards) {
                send.accept(MachineMenu.BUTTON_FACE + selected().ordinal() * 12 + face.ordinal() + (backwards ? 6 : 0));
            }

            @Override
            public void allOff() {
                send.accept(MachineMenu.BUTTON_BULK + selected().ordinal() * 3);
            }

            @Override
            public void copyToAll() {
                send.accept(MachineMenu.BUTTON_BULK + selected().ordinal() * 3 + 1);
            }

            @Override
            public void reset() {
                send.accept(MachineMenu.BUTTON_BULK + selected().ordinal() * 3 + 2);
            }

            @Override
            public boolean autoImport() {
                return menu.autoImport();
            }

            @Override
            public boolean autoExport() {
                return menu.autoExport();
            }

            @Override
            public void toggleAutoImport() {
                send.accept(MachineMenu.BUTTON_AUTO_IMPORT);
            }

            @Override
            public void toggleAutoExport() {
                send.accept(MachineMenu.BUTTON_AUTO_EXPORT);
            }
        });
        Toggle grid = new Toggle("grid", menu::grid, MachineMenu.BUTTON_GRID);
        Toggle mute = new Toggle("mute", menu::mute, MachineMenu.BUTTON_MUTE);
        Toggle effects = new Toggle("effects", menu::effects, MachineMenu.BUTTON_EFFECTS);
        this.toggles = area ? List.of(grid, effects, mute) : List.of(effects, mute);
    }

    Page page() {
        return page;
    }

    void show(Page wanted) {
        if (pages.contains(wanted)) {
            page = wanted;
            menu.itemsShown = wanted == Page.MACHINE;
        }
    }

    /** Where a tab starts: each is as wide as its name, with the room left over shared out evenly. */
    private int tabLeft(int index) {
        var font = Minecraft.getInstance().font;
        int text = 0;
        int before = 0;
        for (int i = 0; i < pages.size(); i++) {
            int w = font.width(title(pages.get(i)));
            text += w;
            if (i < index) {
                before += w;
            }
        }
        return 8 + before + (width - 16 - text) * index / pages.size();
    }

    private int column() {
        return (width - COLUMN) / 2;
    }

    private int sidesLeft() {
        return (width - sides.width()) / 2;
    }

    private static Component title(Page tab) {
        return Component.translatable("gui.arcfarming.tab." + tab.name().toLowerCase(Locale.ROOT));
    }

    void draw(Canvas canvas, int left, int top, int mouseX, int mouseY) {
        canvas.fill(left + 8, top + TABS_TOP + TABS_HEIGHT - 1, left + width - 8, top + TABS_TOP + TABS_HEIGHT, canvas.color(Color.BORDER));
        for (int i = 0; i < pages.size(); i++) {
            int x0 = left + tabLeft(i);
            int x1 = left + tabLeft(i + 1);
            boolean selected = pages.get(i) == page;
            Component title = title(pages.get(i));
            canvas.text(title, x0 + (x1 - x0 - canvas.textWidth(title)) / 2, top + TABS_TOP + 3, canvas.color(selected ? Color.ACCENT : Color.TEXT_MUTED));
            if (selected) {
                canvas.fill(x0, top + TABS_TOP + TABS_HEIGHT - 2, x1, top + TABS_TOP + TABS_HEIGHT, canvas.color(Color.ACCENT));
            }
        }
        int x = left + column();
        int y = top + TOP;
        switch (page) {
            case MACHINE -> {
            }
            case SIDES -> sides.draw(canvas, left + sidesLeft(), y, mouseX, mouseY);
            case AREA -> {
                for (int axis = 0; axis < 3; axis++) {
                    canvas.text(Component.literal(String.valueOf("XYZ".charAt(axis))), x, y + 2, canvas.color(Color.TEXT));
                    Component value = Component.literal(String.valueOf(menu.offset(axis)));
                    canvas.text(value, x + COLUMN - 27 - canvas.textWidth(value) / 2, y + 2, canvas.color(Color.TEXT));
                    button(canvas, left, top, x + COLUMN - 54, y, "-", mouseX, mouseY);
                    button(canvas, left, top, x + COLUMN - 12, y, "+", mouseX, mouseY);
                    y += ROW;
                }
                canvas.text(Component.translatable("gui.arcfarming.area.reset"), x, y + 2, canvas.color(Color.TEXT));
                button(canvas, left, top, x + COLUMN - 12, y, "0", mouseX, mouseY);
            }
            case SETTINGS -> {
                for (Toggle toggle : toggles) {
                    boolean on = toggle.on.getAsBoolean();
                    canvas.text(Component.translatable("gui.arcfarming." + toggle.key), x, y + 2, canvas.color(Color.TEXT));
                    int sx = x + COLUMN - SWITCH_WIDTH;
                    Panels.button(canvas, sx, y, SWITCH_WIDTH, 12, inside(mouseX, mouseY, sx, y, SWITCH_WIDTH, 12), false);
                    int knob = on ? sx + SWITCH_WIDTH - 10 : sx + 2;
                    canvas.fill(knob, y + 2, knob + 8, y + 10, canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
                    y += ROW;
                }
            }
        }
    }

    private static void button(Canvas canvas, int left, int top, int x, int y, String label, int mouseX, int mouseY) {
        Panels.button(canvas, x, y, 12, 12, inside(mouseX, mouseY, x, y, 12, 12), false);
        Component text = Component.literal(label);
        canvas.text(text, x + (13 - canvas.textWidth(text)) / 2, y + 2, canvas.color(Color.TEXT));
    }

    private static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    /** A click at a point relative to the panel; true if a tab or a control took it. */
    boolean click(double x, double y, MouseKey key) {
        if (y >= TABS_TOP && y < TABS_TOP + TABS_HEIGHT && x >= 8 && x < width - 8) {
            if (key == MouseKey.LEFT) {
                for (int i = 0; i < pages.size(); i++) {
                    if (x < tabLeft(i + 1)) {
                        show(pages.get(i));
                        break;
                    }
                }
            }
            return true;
        }
        if (page == Page.MACHINE || x < 0 || x >= width || y < TOP) {
            return false;
        }
        if (page == Page.SIDES) {
            double sx = x - sidesLeft();
            double sy = y - TOP;
            return sx >= 0 && sx < sides.width() && sy < sides.height() && sides.click(sx, sy, key);
        }
        if (key != MouseKey.LEFT) {
            return false;
        }
        int row = (int) (y - TOP) / ROW;
        double cx = x - column();
        if ((y - TOP) % ROW >= 12) {
            return false;
        }
        if (page == Page.SETTINGS) {
            if (row < toggles.size() && cx >= COLUMN - SWITCH_WIDTH && cx < COLUMN) {
                send.accept(toggles.get(row).button);
                return true;
            }
            return false;
        }
        if (row < 3 && cx >= COLUMN - 54 && cx < COLUMN - 42) {
            send.accept(MachineMenu.BUTTON_OFFSET + row * 2);
        } else if (row < 3 && cx >= COLUMN - 12 && cx < COLUMN) {
            send.accept(MachineMenu.BUTTON_OFFSET + row * 2 + 1);
        } else if (row == 3 && cx >= COLUMN - 12 && cx < COLUMN) {
            send.accept(MachineMenu.BUTTON_OFFSET_RESET);
        } else {
            return false;
        }
        return true;
    }

    List<Component> tooltip(int x, int y) {
        return page == Page.SIDES ? sides.tooltip(x - sidesLeft(), y - TOP) : List.of();
    }
}
