package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Rules;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.Gauge;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.UpgradeStrip;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public class MachineScreen extends CoreContainerScreen<MachineMenu> {
    private Gauge energy;
    private Gauge fluid;

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 194);
        inventoryLabelY = 101;
    }

    @Override
    protected void initWidgets() {
        int x = panelLeft();
        int y = panelTop();
        energy = addRenderableWidget(new Gauge(x - 20, y + 20, 14, 60, Component.translatable("gui.arcfarming.energy"), "FE"));
        addExtraArea(() -> new com.itmecasey.barelycore.api.layout.Rect(x - 22, y + 18, 20, 64));
        if (menu.kind.tank > 0) {
            fluid = addRenderableWidget(new Gauge(x - 38, y + 20, 14, 60, Component.translatable("gui.arcfarming.fluid"), "mB"));
            addExtraArea(() -> new com.itmecasey.barelycore.api.layout.Rect(x - 40, y + 18, 20, 64));
        }
        if (menu.kind.area != Rules.Area.NONE) {
            addRenderableWidget(new TextButton(x + 120, y + 18, 48, Component.translatable("gui.arcfarming.grid"),
                    () -> sendButton(MachineMenu.BUTTON_GRID)));
        }
        if (menu.kind == Kind.REACTOR) {
            addRenderableWidget(new TextButton(x + 120, y + 18, 48, Component.translatable("gui.arcfarming.mode"),
                    () -> sendButton(MachineMenu.BUTTON_MODE)));
        }
        if (menu.kind == Kind.BREEDER) {
            addRenderableWidget(new TextButton(x + 92, y + 18, 12, Component.literal("-"), () -> sendButton(MachineMenu.BUTTON_CAP_DOWN)));
            addRenderableWidget(new TextButton(x + 105, y + 18, 12, Component.literal("+"), () -> sendButton(MachineMenu.BUTTON_CAP_UP)));
        }
        UpgradeStrip strip = new UpgradeStrip(x, y, MachineMenu.STRIP, i -> menu.slots.get(menu.kind.slots + i).hasItem(),
                List.of(chip("range"), chip("speed"), chip("fortune")));
        addRenderableOnly(strip);
        addExtraArea(strip::area);
    }

    private static ItemStack chip(String augment) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("arcdriller", augment + "_upgrade")));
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
            default -> Component.literal(menu.size() + "x" + menu.size());
        };
        canvas.text(line, panelLeft() + 8, panelTop() + 20, canvas.color(Color.TEXT_MUTED));
    }
}
