package com.itmecasey.arcfarming.dev;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcfarming.Kind;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.Names;
import com.itmecasey.arcfarming.Resource;
import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.itmecasey.arcfarming.block.MachineBlockEntity;
import com.itmecasey.arcfarming.logic.Dock;
import com.itmecasey.arcfarming.logic.Fields;
import com.itmecasey.arcfarming.logic.Ranch;
import com.itmecasey.arcfarming.logic.Reactor;
import com.itmecasey.barelycore.api.compat.BarelyCoreFluidStack;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Headless self test: builds each machine on a real server, runs it and prints SELFTEST lines, then stops the server. */
public final class SelfTest {
    private static int failures;
    private static int ticks;
    private static int started;
    private static final BlockPos AT = new BlockPos(8, 200, 8);

    private SelfTest() {
    }

    public static void install() {
        if (Boolean.getBoolean("arcfarming.gametest")) {
            // 1.20.1's game test server refuses to start with no tests; this one never finishes, and done() stops the server
            net.minecraft.gametest.framework.GameTestRegistry.getAllTestFunctions().add(new net.minecraft.gametest.framework.TestFunction(
                    "arcfarming", "arcfarming_selftest", "minecraft:igloo/top", 1_000_000, 0L, true, helper -> { }));
        }
        BarelyCoreEvents.serverStarted(server -> server.overworld().setChunkForced(0, 0, true));
        BarelyCoreEvents.serverTick(server -> {
            int now = ++ticks;
            try {
                // entities need their chunk to be ticking, which takes a server a few ticks
                if (started == 0 && (now >= 100 || now >= 5 && server.overworld().isPositionEntityTicking(AT))) {
                    started = now;
                    failures = 0;
                    run(server.overworld());
                } else if (started > 0 && now == started + 4) {
                    later(server);
                }
            } catch (Throwable t) {
                t.printStackTrace();
                check("self test threw " + t, false);
                done(server);
            }
        });
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void done(MinecraftServer server) {
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }

    private static MachineBlockEntity place(ServerLevel level, BlockPos pos, Kind kind) {
        level.setBlock(pos, ModContent.MACHINES.get(kind).defaultBlockState(), 3);
        MachineBlockEntity machine = (MachineBlockEntity) level.getBlockEntity(pos);
        if (kind != Kind.REACTOR) {
            machine.battery().set(kind.capacity);
        }
        return machine;
    }

    private static void clear(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(AT.offset(-7, -3, -7), AT.offset(7, 12, 7))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(20)).forEach(ItemEntity::discard);
        level.getEntitiesOfClass(Animal.class, new AABB(AT).inflate(20)).forEach(Animal::discard);
    }

    private static int count(MachineBlockEntity m, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < m.kind.slots; i++) {
            if (m.getItem(i).is(item)) {
                n += m.getItem(i).getCount();
            }
        }
        return n;
    }

    private static Animal spawn(ServerLevel level, net.minecraft.world.entity.EntityType<? extends Animal> type, BlockPos pos) {
        Animal animal = type.create(level);
        animal.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        animal.setNoAi(true);
        animal.setNoGravity(!(type == EntityType.COW && pos.equals(AT.east())));
        level.addFreshEntity(animal);
        return animal;
    }

    private static void run(ServerLevel level) {
        check("every block name has a block", ModContent.blocks().keySet().equals(Set.copyOf(Names.BLOCKS)));
        check("every item name has an item", ModContent.items().keySet().equals(Set.copyOf(Names.ITEMS)));
        check("replant chip is an Arc Driller augment", Augments.chip("replant") == ModContent.items().get("replant_upgrade"));
        check("magnet chip is an Arc Driller augment", Augments.chip("magnet") == ModContent.items().get("magnet_upgrade"));
        var recipes = level.getServer().getRecipeManager().getRecipes().stream()
                .filter(r -> r.getId().getNamespace().equals("arcfarming")).count();
        check("15 recipes load (" + recipes + ")", recipes == 15);
        ItemStack book = ModContent.BOOK.getDefaultInstance();
        check("the guide book has its 14 pages", book.getTag() != null && book.getTag().getList("pages", 8).size() == 14);
        clear(level);

        BlockState ripe = ((CropBlock) Blocks.WHEAT).getStateForAge(7);
        BlockPos crop = AT.east();
        level.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState(), 2);
        level.setBlock(crop, ripe, 2);
        MachineBlockEntity harvester = place(level, AT, Kind.HARVESTER);
        int before = harvester.energy();
        Fields.harvest(level, AT, harvester);
        check("harvester breaks ripe wheat", level.getBlockState(crop).isAir());
        check("harvester stores the wheat", count(harvester, Items.WHEAT) > 0);
        check("harvesting costs 60 FE", before - harvester.energy() == 60);
        level.setBlock(crop, Blocks.WHEAT.defaultBlockState(), 2);
        Fields.harvest(level, AT, harvester);
        check("harvester leaves young wheat", level.getBlockState(crop).is(Blocks.WHEAT));

        level.setBlock(crop, ripe, 2);
        harvester.setItem(27, new ItemStack(ModContent.items().get("replant_upgrade")));
        Fields.harvest(level, AT, harvester);
        BlockState replanted = level.getBlockState(crop);
        check("replant chip puts the crop back", replanted.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(replanted) == 0);

        BlockPos house = AT.offset(0, 6, 4);
        level.setBlock(house, Blocks.OAK_LOG.defaultBlockState(), 2);
        level.setBlock(house.above(), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
        check("logs without natural leaves are not a tree", Fields.tree(level, house).isEmpty());
        level.setBlock(house.above(), Blocks.OAK_LEAVES.defaultBlockState(), 2);
        check("logs with natural leaves are a tree", Fields.tree(level, house).size() == 2);

        clear(level);
        BlockPos northWest = AT.offset(-1, 0, -1);
        BlockPos southEast = AT.offset(1, 0, 1);
        level.setBlock(northWest.below(), Blocks.FARMLAND.defaultBlockState(), 2);
        level.setBlock(southEast.below(), Blocks.FARMLAND.defaultBlockState(), 2);
        MachineBlockEntity planter = place(level, AT, Kind.PLANTER);
        planter.setItem(8, new ItemStack(Items.CARROT, 4));
        Fields.plant(level, AT, planter);
        check("an empty slot leaves its ninth unplanted", level.getBlockState(northWest).isAir());
        check("the last slot plants the south-east ninth", level.getBlockState(southEast).is(Blocks.CARROTS));
        planter.setItem(0, new ItemStack(Items.WHEAT_SEEDS, 4));
        Fields.plant(level, AT, planter);
        check("the first slot plants the north-west ninth", level.getBlockState(northWest).is(Blocks.WHEAT));

        clear(level);
        BlockPos dry = AT.offset(2, -1, 0);
        level.setBlock(dry, Blocks.FARMLAND.defaultBlockState(), 2);
        level.setBlock(AT.offset(-2, -1, 0), Blocks.DIRT.defaultBlockState(), 2);
        level.setBlock(AT.offset(0, -1, 2), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        level.setBlock(AT.offset(0, 0, 2), Blocks.GRASS.defaultBlockState(), 2);
        MachineBlockEntity pylon = place(level, AT, Kind.PYLON);
        check("pylon takes water", pylon.tank().insert(new BarelyCoreFluidStack(Fluids.WATER, 2000), false) == 2000);
        pylon.tank().extract(0, 2000, false);
        pylon.setItem(0, new ItemStack(Items.WATER_BUCKET));
        Fields.pylon(level, AT, pylon);
        check("the bucket empties into the tank and moves down", pylon.tank().getStack(0).amount() >= 995 && pylon.getItem(0).isEmpty() && pylon.getItem(2).is(Items.BUCKET));
        pylon.tank().insert(new BarelyCoreFluidStack(Fluids.WATER, 2000), false);
        check("pylon slots take only their own items", !pylon.canPlaceItem(0, new ItemStack(Items.DIRT)) && !pylon.canPlaceItem(1, new ItemStack(Items.WATER_BUCKET)) && !pylon.canPlaceItem(2, new ItemStack(Items.BUCKET)));
        check("pylon refuses lava", pylon.tank().insert(new BarelyCoreFluidStack(Fluids.LAVA, 1000), true) == 0);
        Fields.water(level, AT, pylon, 16);
        check("pylon hydrates farmland", level.getBlockState(dry).getValue(FarmBlock.MOISTURE) == 7);
        check("pylon tills dirt", level.getBlockState(AT.offset(-2, -1, 0)).is(Blocks.FARMLAND));
        check("pylon tills more than one block a pass, grass on top or not", level.getBlockState(AT.offset(0, -1, 2)).is(Blocks.FARMLAND));
        level.setBlock(dry, Blocks.FARMLAND.defaultBlockState(), 2);
        Fields.keep(level, AT, pylon);
        check("pylon farmland cannot dry out", level.getBlockState(dry).getValue(FarmBlock.MOISTURE) >= 3);
        check("pylon farmland cannot be trampled", Fields.protects(level, dry) && !Fields.protects(level, dry.offset(60, 0, 0)));

        clear(level);
        MachineBlockEntity reactor = place(level, AT, Kind.REACTOR);
        reactor.setItem(0, new ItemStack(Items.WHEAT, 20));
        check("reactor makes 40 FE a tick", Reactor.power(reactor) && reactor.energy() == 40 && count(reactor, Items.WHEAT) == 19);
        reactor.fuelMode = true;
        for (int i = 0; i < 10; i++) {
            Reactor.refine(reactor);
        }
        check("reactor refines 1000 mB from 10 wheat", reactor.tank().getStack(0).amount() == 1000);
        reactor.setItem(1, new ItemStack(ModContent.EMPTY_CANISTER));
        Reactor.refine(reactor);
        check("reactor fills a canister", count(reactor, ModContent.CANISTER) == 1);
        reactor.setItem(0, ItemStack.EMPTY);
        reactor.work = 0;
        reactor.tank().extract(0, 100_000, false);
        Reactor.power(reactor);
        check("a canister burns for 120k FE", reactor.work == Reactor.FE_PER_CANISTER - 40 && count(reactor, ModContent.EMPTY_CANISTER) == 1);

        clear(level);
        MachineBlockEntity rancher = place(level, AT, Kind.RANCHER);
        spawn(level, EntityType.COW, AT.above());
        Ranch.rancher(level, AT, rancher);
        check("rancher milks a cow", rancher.tank().getStack(0).amount() == 1000);

        clear(level);
        MachineBlockEntity breeder = place(level, AT, Kind.BREEDER);
        Animal one = spawn(level, EntityType.COW, AT.east());
        Animal two = spawn(level, EntityType.COW, AT.west());
        breeder.setItem(0, new ItemStack(Items.WHEAT, 8));
        breeder.penCap = 2;
        Ranch.breeder(level, AT, breeder);
        check("breeder does nothing at the pen cap", !one.isInLove() && !two.isInLove());
        breeder.penCap = 20;
        Ranch.breeder(level, AT, breeder);
        check("breeder feeds a pair", one.isInLove() && two.isInLove() && count(breeder, Items.WHEAT) == 6);

        clear(level);
        MachineBlockEntity separator = place(level, AT, Kind.SEPARATOR);
        Animal baby = spawn(level, EntityType.COW, AT.east());
        baby.setAge(-24000);
        separator.dropPoint = AT.offset(6, 0, 6);
        Ranch.separator(level, AT, separator);
        check("separator picks a baby up without moving it", baby.getUUID().equals(separator.target) && baby.blockPosition().equals(AT.east()));
        Ranch.glide(level, AT, separator);
        for (int i = 0; i < 14; i++) {
            Ranch.glide(level, AT, separator);
        }
        check("the baby is in the air partway", !baby.blockPosition().equals(AT.offset(6, 1, 6)) && baby.getY() > AT.getY() + 0.5);
        for (int i = 0; i < 80 && separator.target != null; i++) {
            Ranch.glide(level, AT, separator);
        }
        check("separator glides a baby to the drop point", baby.blockPosition().equals(AT.offset(6, 1, 6)));
        check("the baby has its gravity back", !baby.isNoGravity());

        clear(level);
        level.setBlock(AT, ModContent.FENCE.defaultBlockState(), 3);
        level.setBlock(AT.east(5), ModContent.FENCE.defaultBlockState(), 3);
        FencePostBlockEntity post = (FencePostBlockEntity) level.getBlockEntity(AT);
        post.battery().set(25_000);
        post.rebuild(level);
        check("fence posts link with a barrier", level.getBlockState(AT.east(2)).is(ModContent.BARRIER));
        BlockState barrier = level.getBlockState(AT.east(2));
        Animal cow = spawn(level, EntityType.COW, AT.above(5));
        check("barrier is solid to a cow", !barrier.getCollisionShape(level, AT.east(2), CollisionContext.of(cow)).isEmpty());
        ItemEntity stick = new ItemEntity(level, AT.getX(), AT.getY(), AT.getZ(), new ItemStack(Items.STICK));
        check("barrier is open to an item", barrier.getCollisionShape(level, AT.east(2), CollisionContext.of(stick)).isEmpty());
        check("switching a side off removes its barrier", !post.toggle(level, Direction.EAST) && level.getBlockState(AT.east(2)).isAir());
        check("switching it back on restores it", post.toggle(level, Direction.EAST) && level.getBlockState(AT.east(2)).is(ModContent.BARRIER));
        post.battery().set(0);
        post.rebuild(level);
        check("an unpowered fence has no barrier", level.getBlockState(AT.east(2)).isAir());

        clear(level);
        MachineBlockEntity sided = place(level, AT, Kind.HARVESTER);
        check("a new machine gives and takes items on every face", sided.takesIn(Resource.ITEMS, Direction.UP) && sided.givesOut(Resource.ITEMS, Direction.UP));
        sided.setFace(Resource.ITEMS, Direction.UP, 1);
        check("an input face takes and does not give", sided.takesIn(Resource.ITEMS, Direction.UP) && !sided.givesOut(Resource.ITEMS, Direction.UP));
        sided.setFace(Resource.ITEMS, Direction.UP, 3);
        check("a face closed to items has no slots", sided.getSlotsForFace(Direction.UP).length == 0);
        check("closing items leaves power open", sided.battery(Direction.UP) != null);
        sided.setFace(Resource.ENERGY, Direction.UP, 1);
        check("a face can be closed to power", sided.battery(Direction.UP) == null);
        check("other faces are unaffected", sided.getSlotsForFace(Direction.DOWN).length == 27 && sided.battery(Direction.DOWN) != null);
        sided.offsetX = 5;
        BlockPos far = AT.offset(5, 0, 1);
        level.setBlock(far.below(), Blocks.FARMLAND.defaultBlockState(), 2);
        level.setBlock(far, ripe, 2);
        Fields.harvest(level, AT, sided);
        check("a moved work area harvests where it was moved to", level.getBlockState(far).isAir());

        clear(level);
        MachineBlockEntity full = place(level, AT, Kind.HARVESTER);
        full.setItem(0, new ItemStack(Items.DIAMOND, 3));
        level.destroyBlock(AT, true);
        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(4), e -> e.getItem().is(Items.DIAMOND));
        check("a broken machine drops its contents", dropped.stream().mapToInt(e -> e.getItem().getCount()).sum() == 3);

        clear(level);
        place(level, AT, Kind.DOCK);
        check("sounds are registered", Names.SOUNDS.stream()
                .allMatch(n -> BuiltInRegistries.SOUND_EVENT.containsKey(ModContent.id(n))));
    }

    private static List<? extends net.minecraft.world.entity.Entity> drones(ServerLevel level) {
        return level.getEntities((net.minecraft.world.entity.Entity) null, new AABB(AT).inflate(12),
                e -> e instanceof Display.ItemDisplay && e.getTags().contains(Dock.TAG + "@" + AT.asLong()));
    }

    private static void later(MinecraftServer server) {
        ServerLevel level = server.overworld();
        // the game test servers only run a handful of ticks, so the drone is not waited for
        Dock.ensure(level, AT);
        check("the dock flies one drone", drones(level).size() == 1);
        level.setBlock(AT, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        check("breaking the dock removes the drone", drones(level).stream().allMatch(e -> e.isRemoved()));
        level.setChunkForced(0, 0, false);
        done(server);
    }
}
