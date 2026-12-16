package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Kind;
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
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The window to the left of a machine screen, as tall as the screen's panel. Icon tabs across its top pick Side Config (with
 * a sub tab per capability), Area where the machine has one, or Settings.
 */
public final class SettingsPanel implements SidePanel.Content {
    enum Page {
        SIDES(Glyph.CUBE), AREA(Glyph.GRID), SETTINGS(Glyph.SETTINGS);

        final Glyph glyph;

        Page(Glyph glyph) {
            this.glyph = glyph;
        }

        Component title() {
            return Component.translatable("gui.arcfarming.tab." + name().toLowerCase(Locale.ROOT));
        }
    }

    private static final int WIDTH = 100;
    private static final int TAB = 16;
    private static final int TABS_TOP = 5;
    private static final int TOP = TABS_TOP + TAB + 9;
    private static final int PAD = 8;
    private static final int ROW = 20;
    private static final int SWITCH_WIDTH = 22;

    /** A row of the Settings tab: a slide switch, or one choice of a radio group. */
    private record Toggle(String key, BooleanSupplier on, int button, boolean radio) {
        Toggle(String key, BooleanSupplier on, int button) {
            this(key, on, button, false);
        }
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
        boolean area = menu.kind.area != Rules.Area.NONE;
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
        List<Toggle> all = new ArrayList<>();
        if (menu.kind == Kind.REACTOR) {
            all.add(new Toggle("mode.fe", () -> !menu.fuelMode(), MachineMenu.BUTTON_MODE, true));
            all.add(new Toggle("mode.fuel", menu::fuelMode, MachineMenu.BUTTON_MODE, true));
        }
        if (area) {
            all.add(grid);
        }
        all.add(effects);
        all.add(mute);
        this.toggles = List.copyOf(all);
    }

    void show(Page wanted) {
        if (pages.contains(wanted)) {
            page = wanted;
        }
    }

    private int tabLeft(int index) {
        int gap = 6;
        return (WIDTH - pages.size() * TAB - (pages.size() - 1) * gap) / 2 + index * (TAB + gap);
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
        int rows = toggles.size() + (menu.kind == Kind.BREEDER ? 2 : 0);
        return Math.max(TOP + sides.height(), TOP + rows * ROW);
    }

    @Override
    public void draw(Canvas canvas, int left, int top, int mouseX, int mouseY) {
        for (int i = 0; i < pages.size(); i++) {
            int x = left + tabLeft(i);
            int y = top + TABS_TOP;
            boolean selected = pages.get(i) == page;
            Panels.button(canvas, x, y, TAB, TAB, inside(mouseX, mouseY, x, y, TAB, TAB), selected);
            canvas.glyphIn(pages.get(i).glyph, x, y, TAB, TAB, canvas.color(selected ? Color.ACCENT : Color.TEXT_MUTED));
        }
        canvas.fill(left + PAD, top + TABS_TOP + TAB + 4, left + WIDTH - PAD, top + TABS_TOP + TAB + 5, canvas.color(Color.BORDER));
        int y = top + TOP;
        switch (page) {
            case SIDES -> sides.draw(canvas, left + sidesLeft(), y - 4, mouseX, mouseY);
            case AREA -> {
                for (int axis = 0; axis < 3; axis++) {
                    canvas.text(Component.literal(String.valueOf("XYZ".charAt(axis))), left + PAD, y + 2, canvas.color(Color.TEXT));
                    Component value = Component.literal(String.valueOf(menu.offset(axis)));
                    canvas.text(value, left + WIDTH - PAD - 27 - canvas.textWidth(value) / 2, y + 2, canvas.color(Color.TEXT));
                    button(canvas, left + WIDTH - PAD - 54, y, "-", mouseX, mouseY);
                    button(canvas, left + WIDTH - PAD - 12, y, "+", mouseX, mouseY);
                    y += ROW;
                }
                canvas.text(Component.translatable("gui.arcfarming.area.reset"), left + PAD, y + 2, canvas.color(Color.TEXT));
                button(canvas, left + WIDTH - PAD - 12, y, "0", mouseX, mouseY);
            }
            case SETTINGS -> {
                for (Toggle toggle : toggles) {
                    boolean on = toggle.on.getAsBoolean();
                    canvas.text(Component.translatable("gui.arcfarming." + toggle.key), left + PAD, y + 2, canvas.color(Color.TEXT));
                    if (toggle.radio) {
                        int rx = left + WIDTH - PAD - 12;
                        Panels.button(canvas, rx, y, 12, 12, inside(mouseX, mouseY, rx, y, 12, 12), false);
                        if (on) {
                            canvas.fill(rx + 3, y + 3, rx + 9, y + 9, canvas.color(Color.ACCENT));
                        }
                        y += ROW;
                        continue;
                    }
                    int sx = left + WIDTH - PAD - SWITCH_WIDTH;
                    Panels.button(canvas, sx, y, SWITCH_WIDTH, 12, inside(mouseX, mouseY, sx, y, SWITCH_WIDTH, 12), false);
                    int knob = on ? sx + SWITCH_WIDTH - 10 : sx + 2;
                    canvas.fill(knob, y + 2, knob + 8, y + 10, canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
                    y += ROW;
                }
                if (menu.kind == Kind.BREEDER) {
                    canvas.text(Component.translatable("gui.arcfarming.pen_cap"), left + PAD, y + 2, canvas.color(Color.TEXT));
                    y += ROW;
                    Component value = Component.literal(String.valueOf(menu.penCap()));
                    canvas.text(value, left + WIDTH / 2 - canvas.textWidth(value) / 2, y + 2, canvas.color(Color.TEXT));
                    button(canvas, left + PAD, y, "-", mouseX, mouseY);
                    button(canvas, left + WIDTH - PAD - 12, y, "+", mouseX, mouseY);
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

    private Page tabAt(double x, double y) {
        for (int i = 0; i < pages.size(); i++) {
            if (inside(x, y, tabLeft(i), TABS_TOP, TAB, TAB)) {
                return pages.get(i);
            }
        }
        return null;
    }

    @Override
    public boolean click(double x, double y, MouseKey key) {
        Page tab = tabAt(x, y);
        if (tab != null) {
            if (key == MouseKey.LEFT) {
                page = tab;
            }
            return true;
        }
        if (y < TOP - 4) {
            return false;
        }
        if (page == Page.SIDES) {
            double sx = x - sidesLeft();
            double sy = y - TOP + 4;
            return sx >= 0 && sx < sides.width() && sy < sides.height() && sides.click(sx, sy, key);
        }
        if (key != MouseKey.LEFT || y < TOP || (y - TOP) % ROW >= 12) {
            return false;
        }
        int row = (int) (y - TOP) / ROW;
        if (page == Page.SETTINGS) {
            if (menu.kind == Kind.BREEDER && row == toggles.size() + 1) {
                if (x >= PAD && x < PAD + 12) {
                    send.accept(MachineMenu.BUTTON_CAP_DOWN);
                } else if (x >= WIDTH - PAD - 12 && x < WIDTH - PAD) {
                    send.accept(MachineMenu.BUTTON_CAP_UP);
                }
                return true;
            }
            if (row < toggles.size() && x >= WIDTH - PAD - SWITCH_WIDTH && !(toggles.get(row).radio && toggles.get(row).on.getAsBoolean())) {
                send.accept(toggles.get(row).button);
            }
            return true;
        }
        boolean minus = x >= WIDTH - PAD - 54 && x < WIDTH - PAD - 42;
        boolean plus = x >= WIDTH - PAD - 12 && x < WIDTH - PAD;
        if (row < 3 && (minus || plus)) {
            send.accept(MachineMenu.BUTTON_OFFSET + row * 2 + (plus ? 1 : 0));
        } else if (row == 3 && plus) {
            send.accept(MachineMenu.BUTTON_OFFSET_RESET);
        }
        return true;
    }

    @Override
    public List<Component> tooltip(int x, int y) {
        Page tab = tabAt(x, y);
        if (tab != null) {
            return List.of(tab.title());
        }
        return page == Page.SIDES ? sides.tooltip(x - sidesLeft(), y - TOP + 4) : List.of();
    }
}
