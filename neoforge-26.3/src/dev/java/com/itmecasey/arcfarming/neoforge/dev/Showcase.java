package com.itmecasey.arcfarming.neoforge.dev;

import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.Menus;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.client.MachineScreen;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;

/**
 * A development-only world with every machine set up and working. Made fresh each time when {@code ARCFARMING_SHOWCASE} is
 * set, and kept going by a tick that refills power and puts crops, trees and wool back. With the value {@code shots} it
 * photographs each station and closes the game.
 */
public final class Showcase {
    private static final String WORLD = "arcfarming_showcase";
    private static boolean loading;
    private static boolean requested;
    private static volatile boolean built;
    private static int idle;
    private static int shotTicks;
    private static int ground;
    private static int ticks;

    private static final String[] NAMES = {"Harvester", "Trees", "Planter", "Hydro-Pylon", "Bio-Reactor",
            "Drone Dock", "Rancher", "Breeder", "Mob Separator", "Fence Emitters"};

    private Showcase() {
    }

    public static void install(boolean client) {
        if (!client) {
            return;
        }
        BarelyCoreClient.tick(minecraft -> tick());
        BarelyCoreEvents.serverTick(Showcase::keep);
    }

    /** The center of a station: two rows of five. */
    private static BlockPos at(int station) {
        return new BlockPos((station % 5) * 24 - 48, ground, station < 5 ? 14 : 42);
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!loading) {
            create(minecraft);
        } else if (!requested && minecraft.level != null && minecraft.player != null && ++idle > 40) {
            requested = true;
            MinecraftServer server = minecraft.getSingleplayerServer();
            server.execute(() -> build(server));
        } else if (built && "shots".equals(System.getenv("ARCFARMING_SHOWCASE"))) {
            shots(minecraft);
        }
    }

    /** A photograph: the station, the camera relative to it, and whether to open its screen (1) with its settings (2). */
    private record Shot(int station, double dx, double dy, double dz, int pitch, int screen) {
    }

    private static final Shot[] SHOTS = {
            new Shot(3, 0.5, 1.0, -2.5, 20, 1), new Shot(0, 0.5, 1.0, -2.5, 20, 1), new Shot(0, 0.5, 4.5, -6.5, 32, 0), new Shot(5, 0.5, 1.4, -1.9, 22, 0),
            new Shot(6, 0.5, 1.0, -2.5, 20, 1), new Shot(7, 0.5, 1.0, -2.5, 20, 4),
            new Shot(2, 0.5, 1.0, -2.5, 20, 1), new Shot(2, 0.5, 1.0, -2.5, 20, 2), new Shot(4, 0.5, 1.0, -2.5, 20, 1),
            new Shot(3, 0.5, 1.0, -2.5, 20, 3), new Shot(3, 0.5, 1.0, -2.5, 20, 4)};

    private static void shots(Minecraft minecraft) {
        int step = 140;
        int index = shotTicks / step;
        int phase = shotTicks % step;
        shotTicks++;
        if (index >= SHOTS.length) {
            System.out.println("ARCFARMING-SHOWCASE shots done");
            minecraft.stop();
            return;
        }
        Shot shot = SHOTS[index];
        BlockPos c = at(shot.station());
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (phase == 0) {
            server.execute(() -> {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    player.closeContainer();
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                    player.getInventory().setSelectedSlot(8);
                    player.getInventory().setItem(8, ItemStack.EMPTY);
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tp "
                            + player.getScoreboardName() + " " + (c.getX() + shot.dx()) + " " + (ground + shot.dy()) + " "
                            + (c.getZ() + shot.dz()) + " 0 " + shot.pitch());
                }
            });
        } else if (phase == 60 && shot.screen() > 0) {
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                if (player.level().getBlockEntity(c) instanceof MachineBlockEntity machine) {
                    Menus.MACHINE.open(player, machine.getDisplayName(), c, (id, inventory, opener) -> machine.createMenu(id, inventory, opener));
                }
            });
        } else if (phase == 100 && shot.screen() >= 2) {
            if (minecraft.gui.screen() instanceof MachineScreen screen) {
                screen.showTab(new String[] {"SIDES", "AREA", "SETTINGS"}[shot.screen() - 2]);
            }
        } else if (phase == step - 2) {
            Screenshot.grab(minecraft.gameDirectory, "showcase_" + index + ".png", minecraft.gameRenderer.mainRenderTarget(),
                    1, message -> { });
        }
    }

    private static void create(Minecraft minecraft) {
        if (minecraft.gui.overlay() != null || minecraft.level != null || minecraft.gui.screen() == null || ++idle < 20) {
            return;
        }
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT);
        loading = true;
        idle = 0;
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }

    private static Item arc(String namespace, String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(namespace, path));
    }

    private static ItemStack chip(String augment, int tier) {
        return new ItemStack(arc("arcdriller", augment + "_upgrade"), tier);
    }

    private static MachineBlockEntity machine(ServerLevel level, BlockPos pos, Kind kind, ItemStack... chips) {
        level.setBlock(pos, ModContent.MACHINES.get(kind).defaultBlockState(), 3);
        MachineBlockEntity machine = (MachineBlockEntity) level.getBlockEntity(pos);
        for (int i = 0; i < chips.length; i++) {
            machine.setItem(kind.slots + i, chips[i]);
        }
        machine.battery().set(kind == Kind.REACTOR ? 0 : kind.capacity);
        machine.sync();
        return machine;
    }

    private static void floor(ServerLevel level, BlockPos center, int r, Block block) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x != 0 || z != 0) {
                    // farmland is shorter than dirt: whoever stands on it is lifted first, or they end up inside the block
                    BlockPos cell = center.offset(x, -1, z);
                    Block.pushEntitiesUp(level.getBlockState(cell), block.defaultBlockState(), level, cell);
                    level.setBlock(cell, block.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void wheat(ServerLevel level, BlockPos center) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos p = center.offset(x, 0, z);
                if ((x != 0 || z != 0) && level.getBlockState(p).isAir()) {
                    level.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 2);
                    level.setBlock(p, ((CropBlock) Blocks.WHEAT).getStateForAge(5 + Math.floorMod(x + z, 3)), 2);
                }
            }
        }
    }

    private static void tree(ServerLevel level, BlockPos base) {
        for (int y = 0; y < 5; y++) {
            level.setBlock(base.above(y), Blocks.OAK_LOG.defaultBlockState(), 2);
        }
        for (int y = 3; y <= 6; y++) {
            int r = y < 5 ? 2 : 1;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    BlockPos p = base.offset(x, y, z);
                    if (level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 2), 2);
                    }
                }
            }
        }
    }

    private static void spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos, int age) {
        Mob mob = type.create(level, EntitySpawnReason.TRIGGERED);
        mob.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        mob.setPersistenceRequired();
        if (age != 0 && mob instanceof Animal animal) {
            animal.setAge(age);
        }
        level.addFreshEntity(mob);
    }

    private static void posts(ServerLevel level, BlockPos center, int r) {
        for (int x = -r; x <= r; x += 2 * r) {
            for (int z = -r; z <= r; z += 2 * r) {
                level.setBlock(center.offset(x, 0, z), ModContent.FENCE.defaultBlockState(), 3);
            }
        }
    }

    private static void build(MinecraftServer server) {
        ServerLevel level = server.overworld();
        ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
        for (int i = 0; i < NAMES.length; i++) {
            ArmorStand label = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.TRIGGERED);
            BlockPos c = at(i);
            label.setPos(c.getX() + 0.5, ground + 4.2, c.getZ() + 0.5);
            label.setInvisible(true);
            label.setNoGravity(true);
            label.setCustomName(Component.literal(NAMES[i]));
            label.setCustomNameVisible(true);
            level.addFreshEntity(label);
        }

        wheat(level, at(0));
        MachineBlockEntity harvester = machine(level, at(0), Kind.HARVESTER, chip("range", 2),
                new ItemStack(arc("arcfarming", "replant_upgrade")), new ItemStack(arc("arcfarming", "magnet_upgrade")));
        harvester.setItem(0, new ItemStack(ModContent.PELLET, 64));

        floor(level, at(1), 5, Blocks.GRASS_BLOCK);
        machine(level, at(1), Kind.HARVESTER, chip("range", 3), new ItemStack(arc("arcfarming", "magnet_upgrade")));
        tree(level, at(1).offset(3, 0, 3));

        floor(level, at(2), 3, Blocks.FARMLAND);
        machine(level, at(2), Kind.PLANTER, chip("range", 1), chip("speed", 2));

        floor(level, at(3), 6, Blocks.DIRT);
        MachineBlockEntity pylon = machine(level, at(3), Kind.PYLON, chip("speed", 5));
        pylon.tank().insert(new BarelyCoreFluidStack(Fluids.WATER, 16_000), false);

        MachineBlockEntity reactor = machine(level, at(4), Kind.REACTOR);
        reactor.setItem(0, new ItemStack(Items.WHEAT, 64));

        machine(level, at(5), Kind.DOCK, chip("range", 3));
        level.setBlock(at(5).south(), Blocks.CHEST.defaultBlockState(), 3);

        posts(level, at(6), 5);
        machine(level, at(6), Kind.RANCHER, chip("range", 2), chip("speed", 2));
        for (int i = 0; i < 3; i++) {
            spawn(level, EntityTypes.SHEEP, at(6).offset(i - 1, 0, 2), 0);
            spawn(level, EntityTypes.COW, at(6).offset(i - 1, 0, -2), 0);
        }

        posts(level, at(7), 5);
        MachineBlockEntity breeder = machine(level, at(7), Kind.BREEDER, chip("range", 3));
        breeder.setItem(0, new ItemStack(Items.WHEAT, 64));
        spawn(level, EntityTypes.COW, at(7).offset(2, 0, 1), 0);
        spawn(level, EntityTypes.COW, at(7).offset(-2, 0, 1), 0);

        MachineBlockEntity separator = machine(level, at(8), Kind.SEPARATOR, chip("range", 2), chip("speed", 1));
        separator.dropPoint = at(8).offset(8, -1, 8);
        level.setBlock(separator.dropPoint, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        separator.sync();
        for (int i = 0; i < 3; i++) {
            spawn(level, EntityTypes.PIG, at(8).offset(i - 1, 0, 2), -24000);
        }

        posts(level, at(9), 5);
        for (int i = 0; i < 3; i++) {
            spawn(level, EntityTypes.HUSK, at(9).offset(i - 1, 0, 0), 0);
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamerule spawn_mobs false");
            player.teleportTo(0.5, ground, -4.5);
            player.getInventory().clearContent();
            List<ItemStack> kit = new ArrayList<>(List.of(new ItemStack(ModContent.WAND), new ItemStack(ModContent.BOOK),
                    chip("range", 5), chip("speed", 5), chip("fortune", 5), new ItemStack(arc("arcfarming", "replant_upgrade")),
                    new ItemStack(arc("arcfarming", "magnet_upgrade")), new ItemStack(ModContent.CANISTER), new ItemStack(ModContent.PELLET, 64)));
            for (int slot = 0; slot < kit.size(); slot++) {
                player.getInventory().setItem(slot, kit.get(slot));
            }
        }
        built = true;
        System.out.println("ARCFARMING-SHOWCASE ready");
    }

    /** Keeps every station working for as long as the world is open. */
    private static void keep(MinecraftServer server) {
        if (!built || ++ticks % 20 != 0) {
            return;
        }
        ServerLevel level = server.overworld();
        int second = ticks / 20;
        for (int i = 0; i < 10; i++) {
            BlockPos c = at(i);
            if (level.getBlockEntity(c) instanceof MachineBlockEntity machine) {
                if (machine.kind != Kind.REACTOR) {
                    machine.battery().set(machine.kind.capacity);
                } else {
                    machine.battery().set(0);
                    machine.setItem(0, new ItemStack(Items.WHEAT, 64));
                }
                // output is thrown away now and then, so no station fills up and stops
                if (second % 30 == 0 && (machine.kind == Kind.HARVESTER || machine.kind == Kind.RANCHER)) {
                    for (int slot = 1; slot < machine.kind.slots; slot++) {
                        machine.setItem(slot, ItemStack.EMPTY);
                    }
                    if (machine.kind == Kind.RANCHER) {
                        machine.setItem(0, ItemStack.EMPTY);
                        machine.tank().extract(0, 100_000, false);
                    } else {
                        machine.setItem(0, i == 0 ? new ItemStack(ModContent.PELLET, 64) : ItemStack.EMPTY);
                    }
                }
            }
            for (int x = -5; x <= 5; x += 10) {
                for (int z = -5; z <= 5; z += 10) {
                    if (level.getBlockEntity(c.offset(x, 0, z)) instanceof FencePostBlockEntity post) {
                        post.battery().set(25_000);
                    }
                }
            }
        }
        if (second % 12 == 0 && level.getBlockState(at(1).offset(3, 0, 3)).isAir()) {
            tree(level, at(1).offset(3, 0, 3));
        }
        if (second % 40 == 0) {
            BlockPos p = at(2);
            for (BlockPos cell : BlockPos.betweenClosed(p.offset(-3, 0, -3), p.offset(3, 0, 3))) {
                if (level.getBlockState(cell).getBlock() instanceof CropBlock) {
                    level.setBlock(cell, Blocks.AIR.defaultBlockState(), 2);
                }
            }
            floor(level, at(3), 6, Blocks.DIRT);
        }
        if (level.getBlockEntity(at(2)) instanceof MachineBlockEntity planter) {
            Item[] crops = {Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.BEETROOT_SEEDS, Items.WHEAT_SEEDS,
                    Items.CARROT, Items.POTATO, Items.BEETROOT_SEEDS, Items.WHEAT_SEEDS};
            for (int slot = 0; slot < crops.length; slot++) {
                planter.setItem(slot, new ItemStack(crops[slot], 64));
            }
        }
        if (level.getBlockEntity(at(3)) instanceof MachineBlockEntity pylon) {
            pylon.tank().insert(new BarelyCoreFluidStack(Fluids.WATER, 16_000), false);
        }
        if (level.getBlockEntity(at(7)) instanceof MachineBlockEntity breeder) {
            breeder.setItem(0, new ItemStack(Items.WHEAT, 64));
        }
        if (second % 4 == 0 && !"shots".equals(System.getenv("ARCFARMING_SHOWCASE"))) {
            var random = level.getRandom();
            BlockPos d = at(5);
            if (level.getEntitiesOfClass(ItemEntity.class, new AABB(d).inflate(7)).size() < 8) {
                level.addFreshEntity(new ItemEntity(level, d.getX() + random.nextInt(11) - 5, ground + 1,
                        d.getZ() + random.nextInt(11) - 5, new ItemStack(Items.APPLE)));
            }
        }
        if (second % 15 == 0) {
            level.getEntitiesOfClass(Sheep.class, new AABB(at(6)).inflate(8)).forEach(sheep -> sheep.setSheared(false));
        }
        if (second % 20 == 0) {
            BlockPos s = at(8);
            List<Animal> pigs = level.getEntitiesOfClass(Animal.class, new AABB(s).inflate(12), a -> a.getType() == EntityTypes.PIG);
            pigs.forEach(Animal::discard);
            for (int i = 0; i < 3; i++) {
                spawn(level, EntityTypes.PIG, s.offset(i - 1, 0, 2), -24000);
            }
            List<Animal> calves = level.getEntitiesOfClass(Animal.class, new AABB(at(7)).inflate(6));
            for (int k = 2; k < calves.size(); k++) {
                calves.get(k).discard();
            }
            calves.forEach(cow -> cow.setAge(0));
        }
    }
}
