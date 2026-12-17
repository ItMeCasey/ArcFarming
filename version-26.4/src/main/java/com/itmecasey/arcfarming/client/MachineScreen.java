package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.barelycore.api.gui.Glyph;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.layout.Dock;
import com.itmecasey.barelycore.api.layout.UpgradeStripLayout;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/** One screen for every machine, with its settings window docked to the left. */
public class MachineScreen extends CoreContainerScreen<MachineMenu> {
    private Gauge energy;
    private Gauge fluid;
    private SettingsPanel settings;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, MachineMenu.WIDTH, MachineMenu.height(menu.kind));
        inventoryLabelX = 8;
        inventoryLabelY = MachineMenu.inventoryY(menu.kind) - 11;
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft();
        int y = panelTop();
        dockSettings();
        int top = MachineMenu.STORAGE_Y;
        energy = addRenderableWidget(new Gauge(x + 8, y + top, 14, MachineMenu.rows(menu.kind) * 18, Component.translatable("gui.arcfarming.energy"), "FE"));
        fluid = menu.kind.tank > 0
                ? addRenderableWidget(new Gauge(x + 8 + MachineMenu.BAR_COLUMN, y + top, 14, MachineMenu.rows(menu.kind) * 18, Component.translatable("gui.arcfarming.fluid"), "mB")) : null;
        UpgradeStripLayout layout = MachineMenu.strip(menu.kind);
        UpgradeStrip strip = new UpgradeStrip(x, y - MachineMenu.STRIP_LIFT, layout, i -> menu.slots.get(menu.kind.slots + i).hasItem(),
                List.of(chip("range"), chip("speed"), chip("fortune")));
        addRenderableWidget(strip);
        addExtraArea(strip::area);
    }

    /** Keeps the settings window against the panel's left edge. Dragging the screen places it where Core would, further out. */
    private void dockSettings() {
        for (var child : children()) {
            if (child instanceof SidePanel panel) {
                panel.place(new Dock(true, panelLeft() + 4, panelLeft() - panel.contentWidth() - 5), panelTop() + 4, panelTop());
            }
        }
    }

    @Override
    protected SidePanel.Content settings() {
        settings = new SettingsPanel(menu, this::sendButton, this::front);
        return settings;
    }

    /** Opens the settings window on one of its tabs, for the showcase's photographs. */
    public void showTab(String name) {
        for (var child : children()) {
            if (child instanceof SidePanel panel) {
                panel.setOpen(true);
            }
        }
        settings.show(SettingsPanel.Page.valueOf(name));
    }

    private Direction front() {
        BlockState state = Minecraft.getInstance().level.getBlockState(menu.pos);
        return state.getBlock() instanceof MachineBlock ? state.getValue(MachineBlock.FACING) : Direction.NORTH;
    }

    private static ItemStack item(String namespace, String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(namespace, path)));
    }

    private static ItemStack chip(String augment) {
        return item("arcdriller", augment + "_upgrade");
    }

    @Override
    protected void updateWidgets() {
        dockSettings();
        energy.update(menu.energy(), menu.kind.capacity, 0xFF00D2FF);
        if (fluid != null) {
            Fluid held = BuiltInRegistries.FLUID.byId(menu.fluidId());
            fluid.update(menu.fluidAmount(), menu.kind.tank, held, Component.translatable("gui.arcfarming.fluid"));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        if (menu.kind == Kind.PYLON) {
            ghost(canvas, MachineBlockEntity.PYLON_WATER, item("minecraft", "water_bucket"));
            ghost(canvas, MachineBlockEntity.PYLON_PELLETS, item("arcfarming", "fertilizer_pellet"));
            ghost(canvas, MachineBlockEntity.PYLON_BUCKETS, item("minecraft", "bucket"));
            Slot in = menu.slots.get(MachineBlockEntity.PYLON_WATER);
            canvas.glyphIn(Glyph.ARROW_DOWN, panelLeft() + in.x, panelTop() + in.y + 18, 16, 16, canvas.color(Color.TEXT_MUTED));
        }
        if (menu.kind == Kind.SEPARATOR) {
            for (int i = 0; i < 4; i++) {
                canvas.text(Component.translatable("gui.arcfarming.separator." + (i + 1)), panelLeft() + 30,
                        panelTop() + MachineMenu.STORAGE_Y + 5 + i * 11, canvas.color(Color.TEXT));
            }
        }
        Component line = switch (menu.kind) {
            case REACTOR -> Component.translatable(menu.fuelMode() ? "gui.arcfarming.mode.fuel" : "gui.arcfarming.mode.fe");
            case BREEDER -> Component.translatable("gui.arcfarming.cap", menu.penCap());
            default -> menu.kind.area == Rules.Area.NONE ? Component.empty() : Component.literal(menu.size() + "x" + menu.size());
        };
        // on the Inventory label's row, against the right edge
        int lineX = panelLeft() + MachineMenu.WIDTH - 8 - canvas.textWidth(line);
        canvas.text(line, lineX, panelTop() + MachineMenu.inventoryY(menu.kind) - 11, canvas.color(Color.TEXT_MUTED));
    }

    /** The item an empty slot takes, washed out. */
    private void ghost(Canvas canvas, int index, ItemStack stack) {
        Slot slot = menu.slots.get(index);
        if (slot.hasItem()) {
            return;
        }
        int x = panelLeft() + slot.x;
        int y = panelTop() + slot.y;
        canvas.fakeItem(stack, x, y);
        canvas.nextLayer();
        canvas.fill(x, y, x + 16, y + 16, canvas.color(Color.PANEL) & 0xFFFFFF | 0xB0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            Slot slot = menu.slots.get(menu.kind.slots + i);
            int x = panelLeft() + slot.x;
            int y = panelTop() + slot.y;
            if (!slot.hasItem() && mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                List<Component> lines = new ArrayList<>();
                for (ItemStack accepted : List.of(chip("range"), chip("speed"), chip("fortune"),
                        item("arcfarming", "replant_upgrade"), item("arcfarming", "magnet_upgrade"))) {
                    lines.add(accepted.getHoverName());
                }
                Canvas.of(graphics).tooltip(lines, mouseX, mouseY);
            }
        }
    }
}
