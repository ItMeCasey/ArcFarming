package com.itmecasey.arcfarming.client;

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
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A machine's settings window: sided input and output, the grid, mute and effects switches, and where the work area is. */
final class SettingsPanel implements SidePanel.Content {
    private static final int ROW = 16;
    private static final int SWITCH_WIDTH = 22;

    private record Toggle(String key, BooleanSupplier on, int button) {
    }

    private final MachineMenu menu;
    private final IntConsumer send;
    private final SideConfig sides;
    private final List<Toggle> toggles;

    SettingsPanel(MachineMenu menu, IntConsumer send, Supplier<Direction> front) {
        this.menu = menu;
        this.send = send;
        this.sides = new SideConfig(new SideConfig.Model() {
            @Override
            public List<Glyph> tabs() {
                return List.of(Glyph.SETTINGS);
            }

            @Override
            public int tab() {
                return 0;
            }

            @Override
            public void selectTab(int tab) {
            }

            @Override
            public FaceState state(FaceLabel face) {
                return menu.state(MachineMenu.direction(face, front.get()));
            }

            @Override
            public ItemStack neighbor(FaceLabel face) {
                var level = Minecraft.getInstance().level;
                return new ItemStack(level.getBlockState(menu.pos.relative(MachineMenu.direction(face, front.get()))).getBlock());
            }

            @Override
            public void cycle(FaceLabel face, boolean backwards) {
                send.accept(MachineMenu.BUTTON_FACE + face.ordinal() + (backwards ? 6 : 0));
            }

            @Override
            public void allOff() {
                send.accept(MachineMenu.BUTTON_ALL_OFF);
            }

            @Override
            public void copyToAll() {
                send.accept(MachineMenu.BUTTON_COPY);
            }

            @Override
            public void reset() {
                send.accept(MachineMenu.BUTTON_RESET);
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
        this.toggles = hasArea() ? List.of(grid, effects, mute) : List.of(effects, mute);
    }

    private boolean hasArea() {
        return menu.kind.area != Rules.Area.NONE;
    }

    @Override
    public int width() {
        return Math.max(sides.width(), 104);
    }

    @Override
    public int height() {
        return sides.height() + toggles.size() * ROW + (hasArea() ? 4 * ROW : 0) + 4;
    }

    @Override
    public void draw(Canvas canvas, int left, int top, int mouseX, int mouseY) {
        sides.draw(canvas, left, top, mouseX, mouseY);
        int y = top + sides.height();
        for (Toggle toggle : toggles) {
            boolean on = toggle.on.getAsBoolean();
            canvas.text(Component.translatable("gui.arcfarming." + toggle.key), left + 6, y + 3, canvas.color(Color.TEXT));
            int x = left + width() - SWITCH_WIDTH - 6;
            Panels.button(canvas, x, y + 1, SWITCH_WIDTH, 12, inside(mouseX, mouseY, x, y + 1, SWITCH_WIDTH, 12), false);
            int knob = on ? x + SWITCH_WIDTH - 10 : x + 2;
            canvas.fill(knob, y + 3, knob + 8, y + 11, canvas.color(on ? Color.ACCENT : Color.TEXT_MUTED));
            y += ROW;
        }
        if (hasArea()) {
            canvas.text(Component.translatable("gui.arcfarming.area"), left + 6, y + 3, canvas.color(Color.TEXT));
            button(canvas, left + width() - 18, y + 1, "0", mouseX, mouseY);
            y += ROW;
            for (int axis = 0; axis < 3; axis++) {
                canvas.text(Component.literal("XYZ".charAt(axis) + "  " + menu.offset(axis)), left + 12, y + 3, canvas.color(Color.TEXT_MUTED));
                button(canvas, left + width() - 32, y + 1, "-", mouseX, mouseY);
                button(canvas, left + width() - 18, y + 1, "+", mouseX, mouseY);
                y += ROW;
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
        if (y < sides.height()) {
            return sides.click(x, y, key);
        }
        if (key != MouseKey.LEFT) {
            return false;
        }
        int row = (int) (y - sides.height()) / ROW;
        if (row < toggles.size()) {
            send.accept(toggles.get(row).button);
            return true;
        }
        int area = row - toggles.size();
        if (!hasArea() || area > 3) {
            return false;
        }
        if (area == 0) {
            if (x >= width() - 18) {
                send.accept(MachineMenu.BUTTON_OFFSET_RESET);
            }
            return true;
        }
        if (x >= width() - 32 && x < width() - 20) {
            send.accept(MachineMenu.BUTTON_OFFSET + (area - 1) * 2);
        } else if (x >= width() - 18) {
            send.accept(MachineMenu.BUTTON_OFFSET + (area - 1) * 2 + 1);
        }
        return true;
    }

    @Override
    public List<Component> tooltip(int x, int y) {
        return y < sides.height() ? sides.tooltip(x, y) : List.of();
    }
}
