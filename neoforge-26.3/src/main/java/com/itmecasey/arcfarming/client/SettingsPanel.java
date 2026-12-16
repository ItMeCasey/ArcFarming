package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Resource;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.Panels;
import com.itmecasey.barelycore.api.client.widget.SideConfig;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.gui.FaceState;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.barelycore.api.layout.FaceLabel;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A machine's settings window: Side Config (a sub tab per capability), Area where the machine has one, and Settings. */
public final class SettingsPanel implements SidePanel.Content {
    private static final int WIDTH = 140;
    private static final int TABS = 16;
    private static final int ROW = 16;
    private static final int SWITCH_WIDTH = 22;

    private enum Page {
        SIDES, AREA, SETTINGS
    }

    private record Toggle(String key, BooleanSupplier on, int button) {
    }

    private final MachineMenu menu;
    private final IntConsumer send;
    private final SideConfig sides;
    private final List<Resource> resources;
    private final List<Page> pages = new ArrayList<>();
    private final List<Toggle> toggles;
    private Page page = Page.SIDES;
    private int resource;

    SettingsPanel(MachineMenu menu, IntConsumer send, Supplier<Direction> front) {
        this.menu = menu;
        this.send = send;
        resources = Arrays.stream(Resource.values()).filter(r -> r.appliesTo(menu.kind)).toList();
        pages.add(Page.SIDES);
        boolean area = menu.kind.area != Rules.Area.NONE;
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

    /** Shows one of the tabs, by its place in the row. */
    public void showTab(int index) {
        page = pages.get(index);
    }

    private int sidesLeft() {
        return (WIDTH - sides.width()) / 2;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return TABS + Math.max(sides.height(), 4 * ROW) + 4;
    }

    private int tabWidth(Page tab) {
        int text = Minecraft.getInstance().font.width(title(tab));
        int total = pages.stream().mapToInt(p -> Minecraft.getInstance().font.width(title(p))).sum();
        return text + (WIDTH - 4 - total) / pages.size();
    }

    private static Component title(Page tab) {
        return Component.translatable("gui.arcfarming.tab." + tab.name().toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public void draw(Canvas canvas, int left, int top, int mouseX, int mouseY) {
        int x = left + 2;
        for (Page tab : pages) {
            int w = tabWidth(tab);
            boolean selected = tab == page;
            Component title = title(tab);
            canvas.text(title, x + (w - canvas.textWidth(title)) / 2, top + 5, canvas.color(selected ? Color.ACCENT : Color.TEXT_MUTED));
            if (selected) {
                canvas.fill(x + 2, top + TABS - 1, x + w - 2, top + TABS, canvas.color(Color.ACCENT));
            }
            x += w;
        }
        int y = top + TABS;
        switch (page) {
            case SIDES -> sides.draw(canvas, left + sidesLeft(), y, mouseX, mouseY);
            case AREA -> {
                for (int axis = 0; axis < 3; axis++) {
                    canvas.text(Component.literal("XYZ".charAt(axis) + "  " + menu.offset(axis)), left + 10, y + 7, canvas.color(Color.TEXT));
                    button(canvas, left + WIDTH - 34, y + 5, "-", mouseX, mouseY);
                    button(canvas, left + WIDTH - 19, y + 5, "+", mouseX, mouseY);
                    y += ROW;
                }
                canvas.text(Component.translatable("gui.arcfarming.area.reset"), left + 10, y + 7, canvas.color(Color.TEXT_MUTED));
                button(canvas, left + WIDTH - 19, y + 5, "0", mouseX, mouseY);
            }
            case SETTINGS -> {
                for (Toggle toggle : toggles) {
                    boolean on = toggle.on.getAsBoolean();
                    canvas.text(Component.translatable("gui.arcfarming." + toggle.key), left + 10, y + 7, canvas.color(Color.TEXT));
                    int sx = left + WIDTH - SWITCH_WIDTH - 7;
                    Panels.button(canvas, sx, y + 5, SWITCH_WIDTH, 12, inside(mouseX, mouseY, sx, y + 5, SWITCH_WIDTH, 12), false);
                    int knob = on ? sx + SWITCH_WIDTH - 10 : sx + 2;
                    canvas.fill(knob, y + 7, knob + 8, y + 15, canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
                    y += ROW;
                }
            }
        }
    }

    private static void button(Canvas canvas, int x, int y, String label, int mouseX, int mouseY) {
        Panels.button(canvas, x, y, 12, 12, inside(mouseX, mouseY, x, y, 12, 12), false);
        Component text = Component.literal(label);
        canvas.text(text, x + (13 - canvas.textWidth(text)) / 2, y + 2, canvas.color(Color.TEXT));
    }

    private static boolean inside(double px, double py, int x, int y, int w, int h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    @Override
    public boolean click(double x, double y, MouseKey key) {
        if (y < TABS) {
            int left = 2;
            for (Page tab : pages) {
                left += tabWidth(tab);
                if (x < left) {
                    page = tab;
                    break;
                }
            }
            return true;
        }
        if (page == Page.SIDES) {
            return sides.click(x - sidesLeft(), y - TABS, key);
        }
        if (key != MouseKey.LEFT || y < TABS + 3) {
            return false;
        }
        int row = (int) (y - TABS - 3) / ROW;
        if (page == Page.SETTINGS) {
            if (row < toggles.size()) {
                send.accept(toggles.get(row).button);
            }
            return true;
        }
        if (row < 3) {
            if (x >= WIDTH - 34 && x < WIDTH - 21) {
                send.accept(MachineMenu.BUTTON_OFFSET + row * 2);
            } else if (x >= WIDTH - 19) {
                send.accept(MachineMenu.BUTTON_OFFSET + row * 2 + 1);
            }
        } else if (row == 3 && x >= WIDTH - 19) {
            send.accept(MachineMenu.BUTTON_OFFSET_RESET);
        }
        return true;
    }

    @Override
    public List<Component> tooltip(int x, int y) {
        return page == Page.SIDES && y >= TABS ? sides.tooltip(x - sidesLeft(), y - TABS) : List.of();
    }
}
