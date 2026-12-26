package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public class ModBuildingBlocks {

    public static final List<DeferredBlock<? extends Block>> ALL_NEW_BLOCKS = new ArrayList<>();
    public static final List<DeferredBlock<? extends Block>> BUILDING_TAB_BLOCKS = new ArrayList<>();
    public static final List<DeferredItem<? extends Item>> ALL_NEW_ITEMS = new ArrayList<>();

    public static final List<WoodSet> WOOD_SETS = new ArrayList<>();
    public static final List<StoneSet> STONE_SETS = new ArrayList<>();

    public record WoodSet(
            String family,
            String baseLogName,
            DeferredBlock<? extends Block> log,
            DeferredBlock<RotatedPillarBlock> strippedLog,
            DeferredBlock<StrippablePillarBlock> wood,
            DeferredBlock<RotatedPillarBlock> strippedWood,
            DeferredBlock<Block> planks,
            DeferredBlock<StairBlock> stairs,
            DeferredBlock<SlabBlock> slab,
            DeferredBlock<FenceBlock> fence,
            DeferredBlock<FenceGateBlock> fenceGate,
            DeferredBlock<DoorBlock> door,
            DeferredBlock<TrapDoorBlock> trapdoor,
            DeferredBlock<ButtonBlock> button,
            DeferredBlock<PressurePlateBlock> pressurePlate,
            boolean isFungal
    ) {}

    public record StoneSet(
            String family,
            DeferredBlock<? extends Block> base,
            DeferredBlock<StairBlock> baseStairs,
            DeferredBlock<SlabBlock> baseSlab,
            DeferredBlock<WallBlock> baseWall,
            DeferredBlock<? extends Block> cobble,
            DeferredBlock<StairBlock> cobbleStairs,
            DeferredBlock<SlabBlock> cobbleSlab,
            DeferredBlock<WallBlock> cobbleWall,
            DeferredBlock<Block> polished,
            DeferredBlock<StairBlock> polishedStairs,
            DeferredBlock<SlabBlock> polishedSlab,
            DeferredBlock<WallBlock> polishedWall,
            DeferredBlock<Block> bricks,
            DeferredBlock<StairBlock> brickStairs,
            DeferredBlock<SlabBlock> brickSlab,
            DeferredBlock<WallBlock> brickWall,
            DeferredBlock<Block> crackedBricks,
            DeferredBlock<RotatedPillarBlock> pillar,
            DeferredBlock<Block> chiseled
    ) {}

    // Thermal Ice Masonry
    public static DeferredBlock<HalfTransparentBlock> THERMAL_ICE_BRICKS;
    public static DeferredBlock<StairBlock> THERMAL_ICE_BRICK_STAIRS;
    public static DeferredBlock<SlabBlock> THERMAL_ICE_BRICK_SLAB;
    public static DeferredBlock<WallBlock> THERMAL_ICE_BRICK_WALL;
    public static DeferredBlock<HalfTransparentBlock> CHISELED_THERMAL_ICE;

    // Ground Covers
    public static DeferredBlock<Block> PACKED_MYCELIAL_PEAT;
    public static DeferredBlock<CarpetBlock> STEAM_MOSS_CARPET;

    // Lighting Blocks (6 clean blocks, 5 items)
    public static DeferredBlock<Block> PRISMATIC_CRYSTAL_LAMP;
    public static DeferredBlock<Block> SELENITE_LAMP;
    public static DeferredBlock<LanternBlock> SPORE_LANTERN;
    public static DeferredBlock<LanternBlock> EMBER_LANTERN;
    public static DeferredBlock<TorchBlock> EMBER_TORCH;
    public static DeferredBlock<WallTorchBlock> EMBER_WALL_TORCH;

    public static void register() {
        // 1. Wood & Fungal Timber Families (3 x 12 = 36 blocks)
        WOOD_SETS.add(registerWoodSet(
                "darkwood", "darkwood_log", "wood",
                MapColor.COLOR_BLUE, 4.0f, 8.0f, SoundType.NETHER_WOOD,
                BlockSetType.DARK_OAK, WoodType.DARK_OAK, false
        ));
        WOOD_SETS.add(registerWoodSet(
                "calcified", "calcified_log", "wood",
                MapColor.QUARTZ, 2.5f, 4.0f, SoundType.WOOD,
                BlockSetType.PALE_OAK, WoodType.PALE_OAK, false
        ));
        WOOD_SETS.add(registerWoodSet(
                "fungal", "fungal_stem", "hyphae",
                MapColor.SAND, 1.8f, 2.5f, SoundType.STEM,
                BlockSetType.CRIMSON, WoodType.CRIMSON, true
        ));

        // 2. Stone & Mineral Masonry Families (80 blocks)
        STONE_SETS.add(registerStoneSet(
                "reibedite",
                Krasyrum.BLOCKMAP.get("krasyrum_stone"),
                Krasyrum.BLOCKMAP.get("krasyrum_cobblestone"),
                "cobbled_reibedite",
                MapColor.COLOR_GRAY, 20f, 1200f, SoundType.DEEPSLATE,
                true, false
        ));
        STONE_SETS.add(registerStoneSet(
                "volcanic_slate",
                Krasyrum.BLOCKMAP.get("volcanic_slate"),
                null, null,
                MapColor.COLOR_BLUE, 22f, 1200f, SoundType.BASALT,
                true, false
        ));
        STONE_SETS.add(registerStoneSet(
                "alabaster",
                Krasyrum.BLOCKMAP.get("weathered_alabaster"),
                null, null,
                MapColor.QUARTZ, 2.5f, 6.0f, SoundType.CALCITE,
                false, true
        ));
        STONE_SETS.add(registerStoneSet(
                "travertine",
                Krasyrum.BLOCKMAP.get("travertine"),
                null, null,
                MapColor.SAND, 2.5f, 6.0f, SoundType.CALCITE,
                false, true
        ));
        STONE_SETS.add(registerStoneSet(
                "marble",
                Krasyrum.BLOCKMAP.get("marble"),
                null, null,
                MapColor.QUARTZ, 3.0f, 8.0f, SoundType.CALCITE,
                false, true
        ));
        STONE_SETS.add(registerStoneSet(
                "mirror_slate",
                Krasyrum.BLOCKMAP.get("mirror_slate"),
                null, null,
                MapColor.COLOR_BLUE, 24f, 1200f, SoundType.DEEPSLATE,
                false, false
        ));

        // 3. Thermal Ice Masonry (5 blocks)
        THERMAL_ICE_BRICKS = registerWithItem("thermal_ice_bricks",
                props -> new HalfTransparentBlock(iceProps(props)));
        THERMAL_ICE_BRICK_STAIRS = registerWithItem("thermal_ice_brick_stairs",
                props -> new StairBlock(THERMAL_ICE_BRICKS.get().defaultBlockState(), iceProps(props)));
        THERMAL_ICE_BRICK_SLAB = registerWithItem("thermal_ice_brick_slab",
                props -> new SlabBlock(iceProps(props)));
        THERMAL_ICE_BRICK_WALL = registerWithItem("thermal_ice_brick_wall",
                props -> new WallBlock(iceProps(props)));
        CHISELED_THERMAL_ICE = registerWithItem("chiseled_thermal_ice",
                props -> new HalfTransparentBlock(iceProps(props)));

        // 4. Ground Covers (2 blocks)
        PACKED_MYCELIAL_PEAT = registerWithItem("packed_mycelial_peat",
                props -> new Block(props.mapColor(MapColor.COLOR_BROWN).strength(1.0f, 2.0f).sound(SoundType.PACKED_MUD)));
        STEAM_MOSS_CARPET = registerWithItem("steam_moss_carpet",
                props -> new CarpetBlock(props.mapColor(MapColor.COLOR_LIGHT_GREEN).strength(0.15f).sound(SoundType.MOSS_CARPET).noOcclusion().pushReaction(PushReaction.DESTROY)));

        // 5. Lighting Blocks (6 blocks, 5 items)
        PRISMATIC_CRYSTAL_LAMP = registerWithItem("prismatic_crystal_lamp",
                props -> new Block(props.mapColor(MapColor.COLOR_PURPLE).strength(1.8f, 5.0f).sound(SoundType.GLASS).lightLevel(state -> 15)));
        SELENITE_LAMP = registerWithItem("selenite_lamp",
                props -> new Block(props.mapColor(MapColor.ICE).strength(1.8f, 5.0f).sound(SoundType.GLASS).lightLevel(state -> 15)));
        SPORE_LANTERN = registerWithItem("spore_lantern",
                props -> new LanternBlock(props.mapColor(MapColor.METAL).forceSolidOn().requiresCorrectToolForDrops().strength(3.5f).sound(SoundType.LANTERN).lightLevel(state -> 15).noOcclusion().pushReaction(PushReaction.DESTROY)));
        EMBER_LANTERN = registerWithItem("ember_lantern",
                props -> new LanternBlock(props.mapColor(MapColor.METAL).forceSolidOn().requiresCorrectToolForDrops().strength(3.5f).sound(SoundType.LANTERN).lightLevel(state -> 15).noOcclusion().pushReaction(PushReaction.DESTROY)));

        EMBER_TORCH = registerNoItem("ember_torch",
                props -> new TorchBlock(ParticleTypes.FLAME, props.noCollision().instabreak().lightLevel(state -> 14).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
        EMBER_WALL_TORCH = registerNoItem("ember_wall_torch",
                props -> new WallTorchBlock(ParticleTypes.FLAME, props.noCollision().instabreak().lightLevel(state -> 14).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)));
        DeferredItem<StandingAndWallBlockItem> emberTorchItem = Krasyrum.ITEMS.registerItem("ember_torch",
                props -> new StandingAndWallBlockItem(EMBER_TORCH.get(), EMBER_WALL_TORCH.get(), Direction.DOWN, props.useBlockDescriptionPrefix()));
        ALL_NEW_ITEMS.add(emberTorchItem);
        BUILDING_TAB_BLOCKS.add(EMBER_TORCH);
    }

    public static void registerStrippables() {
        for (WoodSet set : WOOD_SETS) {
            if (set.log().get() instanceof StrippablePillarBlock logBlock) {
                StrippablePillarBlock.registerStrippable(logBlock, set.strippedLog());
            }
            StrippablePillarBlock.registerStrippable(set.wood().get(), set.strippedWood());
        }
    }

    private static BlockBehaviour.Properties iceProps(BlockBehaviour.Properties props) {
        return props.mapColor(MapColor.ICE)
                .strength(1.4f, 2.5f)
                .friction(0.98f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .lightLevel(state -> 2)
                .requiresCorrectToolForDrops();
    }

    private static WoodSet registerWoodSet(
            String family,
            String baseLogName,
            String woodSuffix,
            MapColor mapColor,
            float strength,
            float blastResistance,
            SoundType sound,
            BlockSetType setType,
            WoodType woodType,
            boolean isFungal
    ) {
        DeferredBlock<? extends Block> log = Krasyrum.BLOCKMAP.get(baseLogName);
        Supplier<BlockBehaviour.Properties> baseProps = () -> BlockBehaviour.Properties.of()
                .mapColor(mapColor)
                .strength(strength, blastResistance)
                .sound(sound);

        String strippedLogName = isFungal ? "stripped_" + baseLogName : "stripped_" + family + "_log";
        String woodName = family + "_" + woodSuffix;
        String strippedWoodName = "stripped_" + woodName;

        DeferredBlock<RotatedPillarBlock> strippedLog = registerWithItem(strippedLogName,
                props -> new RotatedPillarBlock(applyWoodBase(props, mapColor, strength, blastResistance, sound, isFungal)));
        DeferredBlock<StrippablePillarBlock> wood = registerWithItem(woodName,
                props -> new StrippablePillarBlock(applyWoodBase(props, mapColor, strength, blastResistance, sound, isFungal)));
        DeferredBlock<RotatedPillarBlock> strippedWood = registerWithItem(strippedWoodName,
                props -> new RotatedPillarBlock(applyWoodBase(props, mapColor, strength, blastResistance, sound, isFungal)));

        DeferredBlock<Block> planks = registerWithItem(family + "_planks",
                props -> new Block(applyWoodBase(props, mapColor, Math.min(strength, 2.5f), Math.min(blastResistance, 4.0f), sound, isFungal)));
        DeferredBlock<StairBlock> stairs = registerWithItem(family + "_stairs",
                props -> new StairBlock(planks.get().defaultBlockState(), applyWoodBase(props, mapColor, Math.min(strength, 2.5f), Math.min(blastResistance, 4.0f), sound, isFungal)));
        DeferredBlock<SlabBlock> slab = registerWithItem(family + "_slab",
                props -> new SlabBlock(applyWoodBase(props, mapColor, Math.min(strength, 2.5f), Math.min(blastResistance, 4.0f), sound, isFungal)));
        DeferredBlock<FenceBlock> fence = registerWithItem(family + "_fence",
                props -> new FenceBlock(applyWoodBase(props, mapColor, Math.min(strength, 2.5f), Math.min(blastResistance, 4.0f), sound, isFungal)));
        DeferredBlock<FenceGateBlock> fenceGate = registerWithItem(family + "_fence_gate",
                props -> new FenceGateBlock(woodType, applyWoodBase(props, mapColor, Math.min(strength, 2.5f), Math.min(blastResistance, 4.0f), sound, isFungal)));
        DeferredBlock<DoorBlock> door = registerWithItem(family + "_door",
                props -> new DoorBlock(setType, applyWoodBase(props, mapColor, Math.min(strength, 3.0f), Math.min(blastResistance, 3.0f), sound, isFungal).noOcclusion().pushReaction(PushReaction.DESTROY)));
        DeferredBlock<TrapDoorBlock> trapdoor = registerWithItem(family + "_trapdoor",
                props -> new TrapDoorBlock(setType, applyWoodBase(props, mapColor, Math.min(strength, 3.0f), Math.min(blastResistance, 3.0f), sound, isFungal).noOcclusion()));
        DeferredBlock<ButtonBlock> button = registerWithItem(family + "_button",
                props -> new ButtonBlock(setType, 30, props.noCollision().strength(0.5f).pushReaction(PushReaction.DESTROY)));
        DeferredBlock<PressurePlateBlock> pressurePlate = registerWithItem(family + "_pressure_plate",
                props -> new PressurePlateBlock(setType, props.mapColor(mapColor).forceSolidOn().noCollision().strength(0.5f).pushReaction(PushReaction.DESTROY)));

        return new WoodSet(family, baseLogName, log, strippedLog, wood, strippedWood,
                planks, stairs, slab, fence, fenceGate, door, trapdoor, button, pressurePlate, isFungal);
    }

    private static BlockBehaviour.Properties applyWoodBase(
            BlockBehaviour.Properties props,
            MapColor mapColor,
            float strength,
            float blastResistance,
            SoundType sound,
            boolean isFungal
    ) {
        BlockBehaviour.Properties p = props.mapColor(mapColor).strength(strength, blastResistance).sound(sound);
        return isFungal ? p : p.ignitedByLava();
    }

    private static StoneSet registerStoneSet(
            String family,
            DeferredBlock<? extends Block> base,
            DeferredBlock<? extends Block> cobble,
            String cobblePrefix,
            MapColor mapColor,
            float strength,
            float blastResistance,
            SoundType sound,
            boolean hasCracked,
            boolean hasPillar
    ) {
        DeferredBlock<StairBlock> baseStairs = registerWithItem(family + "_stairs",
                props -> new StairBlock(base.get().defaultBlockState(), stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<SlabBlock> baseSlab = registerWithItem(family + "_slab",
                props -> new SlabBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<WallBlock> baseWall = registerWithItem(family + "_wall",
                props -> new WallBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));

        DeferredBlock<StairBlock> cobbleStairs = null;
        DeferredBlock<SlabBlock> cobbleSlab = null;
        DeferredBlock<WallBlock> cobbleWall = null;
        if (cobble != null && cobblePrefix != null) {
            cobbleStairs = registerWithItem(cobblePrefix + "_stairs",
                    props -> new StairBlock(cobble.get().defaultBlockState(), stoneProps(props, mapColor, strength, blastResistance, sound)));
            cobbleSlab = registerWithItem(cobblePrefix + "_slab",
                    props -> new SlabBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));
            cobbleWall = registerWithItem(cobblePrefix + "_wall",
                    props -> new WallBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));
        }

        DeferredBlock<Block> polished = registerWithItem("polished_" + family,
                props -> new Block(stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<StairBlock> polishedStairs = registerWithItem("polished_" + family + "_stairs",
                props -> new StairBlock(polished.get().defaultBlockState(), stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<SlabBlock> polishedSlab = registerWithItem("polished_" + family + "_slab",
                props -> new SlabBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<WallBlock> polishedWall = registerWithItem("polished_" + family + "_wall",
                props -> new WallBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));

        DeferredBlock<Block> bricks = registerWithItem(family + "_bricks",
                props -> new Block(stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<StairBlock> brickStairs = registerWithItem(family + "_brick_stairs",
                props -> new StairBlock(bricks.get().defaultBlockState(), stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<SlabBlock> brickSlab = registerWithItem(family + "_brick_slab",
                props -> new SlabBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));
        DeferredBlock<WallBlock> brickWall = registerWithItem(family + "_brick_wall",
                props -> new WallBlock(stoneProps(props, mapColor, strength, blastResistance, sound)));

        DeferredBlock<Block> crackedBricks = hasCracked
                ? registerWithItem("cracked_" + family + "_bricks",
                        props -> new Block(stoneProps(props, mapColor, strength, blastResistance, sound)))
                : null;
        DeferredBlock<RotatedPillarBlock> pillar = hasPillar
                ? registerWithItem(family + "_pillar",
                        props -> new RotatedPillarBlock(stoneProps(props, mapColor, strength, blastResistance, sound)))
                : null;
        DeferredBlock<Block> chiseled = registerWithItem("chiseled_" + family,
                props -> new Block(stoneProps(props, mapColor, strength, blastResistance, sound)));

        return new StoneSet(family, base, baseStairs, baseSlab, baseWall,
                cobble, cobbleStairs, cobbleSlab, cobbleWall,
                polished, polishedStairs, polishedSlab, polishedWall,
                bricks, brickStairs, brickSlab, brickWall,
                crackedBricks, pillar, chiseled);
    }

    private static BlockBehaviour.Properties stoneProps(
            BlockBehaviour.Properties props,
            MapColor mapColor,
            float strength,
            float blastResistance,
            SoundType sound
    ) {
        return props.mapColor(mapColor).strength(strength, blastResistance).sound(sound).requiresCorrectToolForDrops();
    }

    private static <T extends Block> DeferredBlock<T> registerWithItem(String name, Function<BlockBehaviour.Properties, T> factory) {
        DeferredBlock<T> block = Krasyrum.BLOCKS.registerBlock(name, factory);
        DeferredItem<BlockItem> item = Krasyrum.ITEMS.registerSimpleBlockItem(name, block);
        Krasyrum.BLOCKMAP.put(name, block);
        ALL_NEW_BLOCKS.add(block);
        BUILDING_TAB_BLOCKS.add(block);
        ALL_NEW_ITEMS.add(item);
        return block;
    }

    private static <T extends Block> DeferredBlock<T> registerNoItem(String name, Function<BlockBehaviour.Properties, T> factory) {
        DeferredBlock<T> block = Krasyrum.BLOCKS.registerBlock(name, factory);
        Krasyrum.BLOCKMAP.put(name, block);
        ALL_NEW_BLOCKS.add(block);
        return block;
    }
}
