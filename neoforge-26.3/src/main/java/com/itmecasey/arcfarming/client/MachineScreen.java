package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.SidePanel;
import com.itmecasey.barelycore.api.client.widget.TextButton;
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
        // the settings window: left of the panel, level with its top
        for (var child : children()) {
            if (child instanceof SidePanel panel) {
                panel.place(new Dock(true, x + 4, x - panel.contentWidth() - 5), panel.toggleArea().y(), y);
            }
        }
        int top = MachineMenu.STORAGE_Y;
        energy = addRenderableWidget(new Gauge(x + 8, y + top, 14, MachineMenu.rows(menu.kind) * 18, Component.translatable("gui.arcfarming.energy"), "FE"));
        fluid = menu.kind.tank > 0
                ? addRenderableWidget(new Gauge(x + 8 + MachineMenu.BAR_COLUMN, y + top, 14, MachineMenu.rows(menu.kind) * 18, Component.translatable("gui.arcfarming.fluid"), "mB")) : null;
        int right = x + MachineMenu.WIDTH - 8;
        if (menu.kind == Kind.REACTOR) {
            addRenderableWidget(new TextButton(right - 48, y + 36, 48, Component.translatable("gui.arcfarming.mode"),
                    () -> sendButton(MachineMenu.BUTTON_MODE)));
        }
        if (menu.kind == Kind.BREEDER) {
            addRenderableWidget(new TextButton(right - 25, y + 36, 12, Component.literal("-"), () -> sendButton(MachineMenu.BUTTON_CAP_DOWN)));
            addRenderableWidget(new TextButton(right - 12, y + 36, 12, Component.literal("+"), () -> sendButton(MachineMenu.BUTTON_CAP_UP)));
        }
        UpgradeStripLayout layout = MachineMenu.strip(menu.kind);
        UpgradeStrip strip = new UpgradeStrip(x, y - MachineMenu.STRIP_LIFT, layout, i -> menu.slots.get(menu.kind.slots + i).hasItem(),
                List.of(chip("range"), chip("speed"), chip("fortune")));
        addRenderableOnly(strip);
        addExtraArea(strip::area);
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
        energy.update(menu.energy(), menu.kind.capacity, 0xFF00D2FF);
        if (fluid != null) {
            Fluid held = BuiltInRegistries.FLUID.byId(menu.fluidId());
            fluid.update(menu.fluidAmount(), menu.kind.tank, held, Component.translatable("gui.arcfarming.fluid"));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        Component line = switch (menu.kind) {
            case REACTOR -> Component.translatable(menu.fuelMode() ? "gui.arcfarming.mode.fuel" : "gui.arcfarming.mode.fe");
            case BREEDER -> Component.translatable("gui.arcfarming.cap", menu.penCap());
            default -> menu.kind.area == Rules.Area.NONE ? Component.empty() : Component.literal(menu.size() + "x" + menu.size());
        };
        // on the Inventory label's row, against the right edge
        int lineX = panelLeft() + MachineMenu.WIDTH - 8 - canvas.textWidth(line);
        canvas.text(line, lineX, panelTop() + MachineMenu.inventoryY(menu.kind) - 11, canvas.color(Color.TEXT_MUTED));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
