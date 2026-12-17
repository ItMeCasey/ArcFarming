package com.itmecasey.arcfarming;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcfarming.compat.ScriptReads;
import com.itmecasey.arcfarming.menu.MachineMenu;
import com.itmecasey.arcfarming.script.ArcApi;
import com.itmecasey.arcfarming.script.KubeJsBridge;
import com.itmecasey.arcfarming.script.ModJsBridge;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.nio.file.Path;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluid;
import com.itmecasey.barelycore.api.fluid.BarelyCoreFluids;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.Entry;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.barelycore.api.storage.BarelyCoreStorages;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

/** Everything the mod registers and wires up, against Barely Core. Nothing here touches {@link ModContent} while it runs. */
public final class ArcFarming {
    public static BarelyCoreFluid bioFuel;

    private ArcFarming() {
    }

    public static void init(Path gameDir) {
        FarmConfig.register();
        bioFuel = BarelyCoreFluids.registerWithoutBucket(ModInfo.ID, "bio_fuel", 0x5FD35A);
        register(Registries.SOUND_EVENT, Names.SOUNDS, name -> ModContent.sounds().get(name));
        register(Registries.BLOCK, Names.BLOCKS, name -> ModContent.blocks().get(name));
        register(Registries.ITEM, Names.ITEMS, name -> ModContent.items().get(name));
        register(Registries.BLOCK_ENTITY_TYPE, List.of("machine", "fence_emitter"),
                name -> name.equals("machine") ? ModContent.MACHINE_ENTITY : ModContent.FENCE_ENTITY);
        Augments.register("replant", () -> ModContent.items().get("replant_upgrade"));
        Augments.register("magnet", () -> ModContent.items().get("magnet_upgrade"));

        Menus.MACHINE = BarelyCoreMenu.register(ModInfo.ID, "machine", PayloadCodec.of((buf, pos) -> buf.writeBlockPos(pos), buf -> buf.readBlockPos()),
                (id, inventory, pos) -> new MachineMenu(id, inventory, pos));
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup.arcfarming"),
                () -> ModContent.items().get("harvester"), output -> ModContent.items().values().forEach(output::accept));

        BarelyCoreStorages.exposeEnergy(() -> ModContent.MACHINE_ENTITY, (machine, side) -> machine.battery(side));
        BarelyCoreStorages.exposeEnergy(() -> ModContent.FENCE_ENTITY, (post, side) -> post.battery());
        BarelyCoreStorages.exposeItems(() -> ModContent.MACHINE_ENTITY, (machine, side) -> machine);
        BarelyCoreStorages.exposeFluids(() -> ModContent.MACHINE_ENTITY, (machine, side) -> machine.tank(side));

        // optional scripting: the ArcFarming global for ModJS, and a helper script for KubeJS
        BarelyCoreEvents.serverStarted(server -> ArcApi.read(new ScriptReads(server)));
        BarelyCoreEvents.serverStopping(server -> ArcApi.read(null));
        if (BarelyCoreMods.isLoaded("modjs")) {
            ModJsBridge.install();
        }
        if (BarelyCoreMods.isLoaded("kubejs")) {
            KubeJsBridge.install(gameDir);
        }

        BarelyCoreEvents.playerJoin(player -> {
            String tag = "arcfarming.guide_book";
            if (FarmConfig.bookOnFirstJoin.get() && player.addTag(tag)) {
                ItemStack book = ModContent.BOOK.getDefaultInstance();
                if (!player.getInventory().add(book)) {
                    net.minecraft.world.Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), book);
                }
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(ResourceKey<? extends Registry> registry, List<String> names, Function<String, Object> values) {
        List<Entry> entries = new ArrayList<>();
        for (String name : names) {
            entries.add(new Entry(ModInfo.ID, name, (Function<ResourceLocation, Object>) id -> values.apply(name)));
        }
        BarelyCoreRegistrations.registerAll((ResourceKey) registry, (Iterable) entries);
    }
}
