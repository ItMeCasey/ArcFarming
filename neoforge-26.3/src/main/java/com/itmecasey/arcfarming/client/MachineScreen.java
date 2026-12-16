package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.block.MachineBlock;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.MouseKey;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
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

/** One window for every machine: tabs across the top for the machine itself, its side config, its area and its settings. */
public class MachineScreen extends CoreContainerScreen<MachineMenu> {
    private Gauge energy;
    private Gauge fluid;
    private SettingsPages pages;
    private final List<java.util.function.Consumer<Boolean>> machineWidgets = new ArrayList<>();

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, MachineMenu.width(menu.kind), MachineMenu.HEIGHT);
        inventoryLabelX = 8 + (MachineMenu.width(menu.kind) - 176) / 2;
        inventoryLabelY = MachineMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void initWidgets() {
        if (pages == null) {
            pages = new SettingsPages(menu, this::sendButton, this::front);
        }
        machineWidgets.clear();
        int x = panelLeft();
        int y = panelTop();
        int top = MachineMenu.STORAGE_Y;
        energy = machineWidget(new Gauge(x + 8, y + top, 14, 54, Component.translatable("gui.arcfarming.energy"), "FE"));
        fluid = menu.kind.tank > 0
                ? machineWidget(new Gauge(x + 8 + MachineMenu.BAR_COLUMN, y + top, 14, 54, Component.translatable("gui.arcfarming.fluid"), "mB")) : null;
        int right = x + MachineMenu.width(menu.kind) - 8;
        if (menu.kind == Kind.REACTOR) {
            machineWidget(new TextButton(right - 48, y + 36, 48, Component.translatable("gui.arcfarming.mode"),
                    () -> sendButton(MachineMenu.BUTTON_MODE)));
        }
        if (menu.kind == Kind.BREEDER) {
            machineWidget(new TextButton(right - 25, y + 36, 12, Component.literal("-"), () -> sendButton(MachineMenu.BUTTON_CAP_DOWN)));
            machineWidget(new TextButton(right - 12, y + 36, 12, Component.literal("+"), () -> sendButton(MachineMenu.BUTTON_CAP_UP)));
        }
        UpgradeStripLayout layout = MachineMenu.strip(menu.kind);
        UpgradeStrip strip = new UpgradeStrip(x, y - MachineMenu.STRIP_LIFT, layout, i -> menu.slots.get(menu.kind.slots + i).hasItem(),
                List.of(chip("range"), chip("speed"), chip("fortune")));
        addRenderableOnly(strip);
        addExtraArea(strip::area);
    }

    private Gauge machineWidget(Gauge widget) {
        machineWidgets.add(shown -> widget.visible = shown);
        return addRenderableWidget(widget);
    }

    private void machineWidget(TextButton widget) {
        machineWidgets.add(shown -> widget.visible = shown);
        addRenderableWidget(widget);
    }

    /** Opens a tab by name, for the showcase's photographs. */
    public void showTab(String name) {
        pages.show(SettingsPages.Page.valueOf(name));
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
        boolean machine = pages.page() == SettingsPages.Page.MACHINE;
        machineWidgets.forEach(widget -> widget.accept(machine));
        energy.update(menu.energy(), menu.kind.capacity, 0xFF00D2FF);
        if (fluid != null) {
            Fluid held = BuiltInRegistries.FLUID.byId(menu.fluidId());
            fluid.update(menu.fluidAmount(), menu.kind.tank, held, Component.translatable("gui.arcfarming.fluid"));
        }
    }

    @Override
    protected boolean onClick(double x, double y, MouseKey key) {
        return pages.click(x - panelLeft(), y - panelTop(), key) || super.onClick(x, y, key);
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(title, titleLabelX, titleLabelY, canvas.color(Color.TEXT));
        if (pages.page() == SettingsPages.Page.MACHINE) {
            canvas.text(playerInventoryTitle, inventoryLabelX, inventoryLabelY, canvas.color(Color.TEXT_MUTED));
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        pages.draw(canvas, panelLeft(), panelTop(), mouseX, mouseY);
        if (pages.page() != SettingsPages.Page.MACHINE) {
            return;
        }
        Component line = switch (menu.kind) {
            case REACTOR -> Component.translatable(menu.fuelMode() ? "gui.arcfarming.mode.fuel" : "gui.arcfarming.mode.fe");
            case BREEDER -> Component.translatable("gui.arcfarming.cap", menu.penCap());
            default -> menu.kind.area == Rules.Area.NONE ? Component.empty() : Component.literal(menu.size() + "x" + menu.size());
        };
        int lineX = menu.kind == Kind.REACTOR || menu.kind == Kind.BREEDER ? MachineMenu.storageLeft(menu.kind) : 8;
        int lineY = menu.kind == Kind.REACTOR || menu.kind == Kind.BREEDER ? 93 : 93;
        canvas.text(line, panelLeft() + lineX, panelTop() + lineY, canvas.color(Color.TEXT_MUTED));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        List<Component> tip = pages.tooltip(mouseX - panelLeft(), mouseY - panelTop());
        if (!tip.isEmpty()) {
            Canvas.of(graphics).tooltip(tip, mouseX, mouseY);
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
