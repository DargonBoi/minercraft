package com.dargonboi.krasyrum.datagen;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.StoneSet;
import com.dargonboi.krasyrum.block.ModBuildingBlocks.WoodSet;
import com.dargonboi.krasyrum.item.ModFoods;
import com.dargonboi.krasyrum.item.ModIngots;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.stream.Stream;

public class ModModelProvider extends ModelProvider {

    public ModModelProvider(PackOutput output) {
        super(output, Krasyrum.MODID);
    }

    private static final String[] A2_BLOCKS = {
            "tungsten_block", "raw_tungsten_block",
            "therium_block", "raw_therium_block",
            "tungsten_ore", "volcanic_slate_tungsten_ore", "frost_slate_tungsten_ore",
            "mirror_slate_veranium_ore", "alabaster_veranium_ore", "volcanic_slate_veranium_ore",
            "spore_slate_therium_ore", "volcanic_slate_therium_ore", "mirror_slate_therium_ore",
            "krasyrum_portal_frame",
            "packed_thermal_ice",
            "pressurized_thermal_ice",
            "mineral_tufa",
            "amber_sap_root",
            "mycelial_root_soil",
            "amber_polypore_cap",
            "amber_polypore_gills"
    };

    private static final String[] CRYSTAL_BLOCKS = {
            "thermal_ice_crystal",
            "small_thermal_ice_crystal",
            "bioluminescent_fan"
    };

    private static final String[] AQUIFER_SEGMENT_BLOCKS = {
            "abyssal_glow_vine",
            "abyssal_glow_vine_plant",
            "abyssal_kelp",
            "abyssal_kelp_plant",
            "amber_sap_tendril",
            "amber_sap_tendril_plant",
            "hollow_root_bush"
    };

    private static final String[] A2_ITEMS = {
            "raw_tungsten", "crushed_tungsten", "purified_tungsten", "tungsten_shard",
            "caldera_armor_trim_smithing_template", "rift_armor_trim_smithing_template",
            "acid_bucket",
            "blue_nanitarium_band", "red_nanitarium_sigil", "veranium_spark_charm",
            "therium_conduit", "tungsten_ballast",
            "krasyrum_portal_core"
    };

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.concat(
                Stream.concat(
                        ModBuildingBlocks.ALL_NEW_BLOCKS.stream(),
                        Stream.of(ModBlocks.DARKWOOD_SAPLING, ModBlocks.KARST_SAPLING)
                ),
                Stream.concat(
                        Stream.concat(Stream.of(A2_BLOCKS), Stream.of(CRYSTAL_BLOCKS)),
                        Stream.of(AQUIFER_SEGMENT_BLOCKS)
                ).map(Krasyrum.BLOCKMAP::get)
        ).map(holder -> holder.get().builtInRegistryHolder());
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        Stream<Item> a2BlockItems = Stream.concat(
                        Stream.concat(Stream.of(A2_BLOCKS), Stream.of(CRYSTAL_BLOCKS)),
                        Stream.of("abyssal_glow_vine", "abyssal_kelp", "amber_sap_tendril", "hollow_root_bush")
                ).map(id -> Krasyrum.BLOCKMAP.get(id).get().asItem());
        Stream<Item> a2FlatItems = Stream.of(A2_ITEMS).map(id -> switch (id) {
            case "tungsten_shard" -> ModIngots.TUNGSTEN_SHARD.get();
            case "caldera_armor_trim_smithing_template" -> ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get();
            case "rift_armor_trim_smithing_template" -> ModIngots.RIFT_ARMOR_TRIM_SMITHING_TEMPLATE.get();
            case "acid_bucket" -> ModIngots.ACID_BUCKET.get();
            case "blue_nanitarium_band" -> ModIngots.BLUE_NANITARIUM_BAND.get();
            case "red_nanitarium_sigil" -> ModIngots.RED_NANITARIUM_SIGIL.get();
            case "veranium_spark_charm" -> ModIngots.VERANIUM_SPARK_CHARM.get();
            case "therium_conduit" -> ModIngots.THERIUM_CONDUIT.get();
            case "tungsten_ballast" -> ModIngots.TUNGSTEN_BALLAST.get();
            case "krasyrum_portal_core" -> ModIngots.KRASYRUM_PORTAL_CORE.get();
            default -> Krasyrum.ITEMMAP.get(id).get();
        });
        return Stream.concat(
                Stream.concat(
                        ModBuildingBlocks.ALL_NEW_ITEMS.stream().map(holder -> holder.get()),
                        Stream.of(
                                ModBlocks.DARKWOOD_SAPLING.get().asItem(),
                                ModBlocks.KARST_SAPLING.get().asItem(),
                                ModIngots.DARKWOOD_HANDLE.get(),
                                ModIngots.BLUE_NANITARIUM_SHARD.get(),
                                ModIngots.RED_NANITARIUM_SHARD.get(),
                                ModIngots.VERANIUM_SHARD.get(),
                                ModIngots.THERIUM_SHARD.get(),
                                Krasyrum.ITEMMAP.get("purified_blue_nanitarium").get(),
                                Krasyrum.ITEMMAP.get("purified_red_nanitarium").get(),
                                Krasyrum.ITEMMAP.get("purified_veranium").get(),
                                Krasyrum.ITEMMAP.get("purified_therium").get(),
                                ModFoods.MUSHROOM_SKEWER.get(),
                                ModFoods.CHARRED_MUSHROOM_SKEWER.get(),
                                ModFoods.SPOREFEN_MEDLEY_STEW.get(),
                                ModFoods.GLOWING_FUNGAL_BROTH.get()
                        )
                ),
                Stream.concat(a2BlockItems, a2FlatItems)
        ).map(Item::builtInRegistryHolder);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        for (WoodSet wood : ModBuildingBlocks.WOOD_SETS) {
            registerWoodSet(blockModels, wood);
        }
        for (StoneSet stone : ModBuildingBlocks.STONE_SETS) {
            registerStoneSet(blockModels, stone);
        }

        // Thermal Ice Masonry
        Material iceBrickTex = blockTex("thermal_ice_bricks");
        cubeAllBlock(blockModels, ModBuildingBlocks.THERMAL_ICE_BRICKS.get(), iceBrickTex);
        stairsBlock(blockModels, ModBuildingBlocks.THERMAL_ICE_BRICK_STAIRS.get(), iceBrickTex);
        slabBlock(blockModels, ModBuildingBlocks.THERMAL_ICE_BRICK_SLAB.get(), ModBuildingBlocks.THERMAL_ICE_BRICKS.get(), iceBrickTex);
        wallBlock(blockModels, ModBuildingBlocks.THERMAL_ICE_BRICK_WALL.get(), iceBrickTex);
        cubeAllBlock(blockModels, ModBuildingBlocks.CHISELED_THERMAL_ICE.get(), blockTex("chiseled_thermal_ice"));

        // Ground Covers
        cubeAllBlock(blockModels, ModBuildingBlocks.PACKED_MYCELIAL_PEAT.get(), blockTex("packed_mycelial_peat"));
        carpetBlock(blockModels, ModBuildingBlocks.STEAM_MOSS_CARPET.get(), blockTex("steam_moss"));

        // Lighting
        cubeAllBlock(blockModels, ModBuildingBlocks.PRISMATIC_CRYSTAL_LAMP.get(), blockTex("prismatic_crystal_lamp"));
        cubeAllBlock(blockModels, ModBuildingBlocks.SELENITE_LAMP.get(), blockTex("selenite_lamp"));
        lanternBlock(blockModels, ModBuildingBlocks.SPORE_LANTERN.get(), "spore_lantern");
        lanternBlock(blockModels, ModBuildingBlocks.EMBER_LANTERN.get(), "ember_lantern");
        torchBlock(blockModels, ModBuildingBlocks.EMBER_TORCH.get(), ModBuildingBlocks.EMBER_WALL_TORCH.get(), "ember_torch");

        // Saplings
        crossBlock(blockModels, ModBlocks.DARKWOOD_SAPLING.get(), "darkwood_sapling");
        crossBlock(blockModels, ModBlocks.KARST_SAPLING.get(), "karst_sapling");

        // Milestone A1 Items
        String[] flatItems = {
                "darkwood_handle",
                "blue_nanitarium_shard",
                "red_nanitarium_shard",
                "veranium_shard",
                "therium_shard",
                "purified_blue_nanitarium",
                "purified_red_nanitarium",
                "purified_veranium",
                "purified_therium",
                "mushroom_skewer",
                "charred_mushroom_skewer",
                "sporefen_medley_stew",
                "glowing_fungal_broth"
        };
        for (String id : flatItems) {
            Item item = switch (id) {
                case "darkwood_handle" -> ModIngots.DARKWOOD_HANDLE.get();
                case "blue_nanitarium_shard" -> ModIngots.BLUE_NANITARIUM_SHARD.get();
                case "red_nanitarium_shard" -> ModIngots.RED_NANITARIUM_SHARD.get();
                case "veranium_shard" -> ModIngots.VERANIUM_SHARD.get();
                case "therium_shard" -> ModIngots.THERIUM_SHARD.get();
                case "mushroom_skewer" -> ModFoods.MUSHROOM_SKEWER.get();
                case "charred_mushroom_skewer" -> ModFoods.CHARRED_MUSHROOM_SKEWER.get();
                case "sporefen_medley_stew" -> ModFoods.SPOREFEN_MEDLEY_STEW.get();
                case "glowing_fungal_broth" -> ModFoods.GLOWING_FUNGAL_BROTH.get();
                default -> Krasyrum.ITEMMAP.get(id).get();
            };
            registerFlatItem(blockModels, item, itemTex(id));
        }

        // Checkpoint A2 Deep Ore & Storage Blocks + Tungsten Items
        for (String id : A2_BLOCKS) {
            cubeAllBlock(blockModels, Krasyrum.BLOCKMAP.get(id).get(), blockTex(id));
        }
        // 6-directional Thermal Ice Crystal Clusters & Bioluminescent Sea Fan
        for (String id : CRYSTAL_BLOCKS) {
            crystalClusterBlock(blockModels, Krasyrum.BLOCKMAP.get(id).get(), id);
        }
        // Waitomo-style glowing vines & luminous aquifer kelp
        crossBlockWithTex(blockModels, ModBlocks.ABYSSAL_GLOW_VINE.get(), "abyssal_glow_vine_tip", true);
        crossBlockWithTex(blockModels, ModBlocks.ABYSSAL_GLOW_VINE_PLANT.get(), "abyssal_glow_vine_body", false);
        crossBlockWithTex(blockModels, ModBlocks.ABYSSAL_KELP.get(), "abyssal_kelp_tip", true);
        crossBlockWithTex(blockModels, ModBlocks.ABYSSAL_KELP_PLANT.get(), "abyssal_kelp_body", false);
        // Root-Bound Hollows glowing tendrils & root bush
        crossBlockWithTex(blockModels, ModBlocks.AMBER_SAP_TENDRIL.get(), "amber_sap_tendril_tip", true);
        crossBlockWithTex(blockModels, ModBlocks.AMBER_SAP_TENDRIL_PLANT.get(), "amber_sap_tendril_body", false);
        crossBlock(blockModels, Krasyrum.BLOCKMAP.get("hollow_root_bush").get(), "hollow_root_bush");
        for (String id : A2_ITEMS) {
            Item item = switch (id) {
                case "tungsten_shard" -> ModIngots.TUNGSTEN_SHARD.get();
                case "caldera_armor_trim_smithing_template" -> ModIngots.CALDERA_ARMOR_TRIM_SMITHING_TEMPLATE.get();
                case "rift_armor_trim_smithing_template" -> ModIngots.RIFT_ARMOR_TRIM_SMITHING_TEMPLATE.get();
                case "acid_bucket" -> ModIngots.ACID_BUCKET.get();
                case "blue_nanitarium_band" -> ModIngots.BLUE_NANITARIUM_BAND.get();
                case "red_nanitarium_sigil" -> ModIngots.RED_NANITARIUM_SIGIL.get();
                case "veranium_spark_charm" -> ModIngots.VERANIUM_SPARK_CHARM.get();
                case "therium_conduit" -> ModIngots.THERIUM_CONDUIT.get();
                case "tungsten_ballast" -> ModIngots.TUNGSTEN_BALLAST.get();
                case "krasyrum_portal_core" -> ModIngots.KRASYRUM_PORTAL_CORE.get();
                default -> Krasyrum.ITEMMAP.get(id).get();
            };
            registerFlatItem(blockModels, item, itemTex(id));
        }
    }

    private void registerWoodSet(BlockModelGenerators bmg, WoodSet wood) {
        String fam = wood.family();
        String logTexSide = wood.isFungal() ? "fungal_stem" : fam + "_log_side";
        String logTexTop = wood.isFungal() ? "fungal_stem_top" : fam + "_log_top";
        String strippedSide = wood.isFungal() ? "stripped_fungal_stem_side" : "stripped_" + fam + "_log_side";
        String strippedTop = wood.isFungal() ? "stripped_fungal_stem_top" : "stripped_" + fam + "_log_top";

        pillarBlock(bmg, wood.strippedLog().get(), blockTex(strippedSide), blockTex(strippedTop));
        pillarBlock(bmg, wood.wood().get(), blockTex(logTexSide), blockTex(logTexSide));
        pillarBlock(bmg, wood.strippedWood().get(), blockTex(strippedSide), blockTex(strippedSide));

        Material plankTex = blockTex(fam + "_planks");
        cubeAllBlock(bmg, wood.planks().get(), plankTex);
        stairsBlock(bmg, wood.stairs().get(), plankTex);
        slabBlock(bmg, wood.slab().get(), wood.planks().get(), plankTex);
        fenceBlock(bmg, wood.fence().get(), plankTex);
        fenceGateBlock(bmg, wood.fenceGate().get(), plankTex);
        doorBlock(bmg, wood.door().get(), fam + "_door");
        trapdoorBlock(bmg, wood.trapdoor().get(), blockTex(fam + "_trapdoor"));
        buttonBlock(bmg, wood.button().get(), plankTex);
        pressurePlateBlock(bmg, wood.pressurePlate().get(), plankTex);
    }

    private void registerStoneSet(BlockModelGenerators bmg, StoneSet stone) {
        String fam = stone.family();

        // Base block textures (handle non-uniform existing stone names!)
        Material baseSide;
        Material baseTop;
        if ("reibedite".equals(fam)) {
            baseSide = baseTop = blockTex("krasyrum_stone");
        } else if ("volcanic_slate".equals(fam)) {
            baseSide = blockTex("volcanic_slate_side");
            baseTop = blockTex("volcanic_slate_top");
        } else if ("alabaster".equals(fam)) {
            baseSide = baseTop = blockTex("weathered_alabaster");
        } else if ("travertine".equals(fam)) {
            baseSide = blockTex("travertine_side");
            baseTop = blockTex("travertine_top");
        } else {
            baseSide = baseTop = blockTex(fam);
        }

        stairsBlock(bmg, stone.baseStairs().get(), baseSide, baseTop, baseTop);
        slabBlock(bmg, stone.baseSlab().get(), stone.base().get(), baseSide, baseTop, baseTop);
        wallBlock(bmg, stone.baseWall().get(), baseSide);

        if (stone.cobble() != null && stone.cobbleStairs() != null) {
            Material cobbleTex = blockTex("krasyrum_cobblestone");
            stairsBlock(bmg, stone.cobbleStairs().get(), cobbleTex);
            slabBlock(bmg, stone.cobbleSlab().get(), stone.cobble().get(), cobbleTex);
            wallBlock(bmg, stone.cobbleWall().get(), cobbleTex);
        }

        Material polTex = blockTex("polished_" + fam);
        cubeAllBlock(bmg, stone.polished().get(), polTex);
        stairsBlock(bmg, stone.polishedStairs().get(), polTex);
        slabBlock(bmg, stone.polishedSlab().get(), stone.polished().get(), polTex);
        wallBlock(bmg, stone.polishedWall().get(), polTex);

        Material brickTex = blockTex(fam + "_bricks");
        cubeAllBlock(bmg, stone.bricks().get(), brickTex);
        stairsBlock(bmg, stone.brickStairs().get(), brickTex);
        slabBlock(bmg, stone.brickSlab().get(), stone.bricks().get(), brickTex);
        wallBlock(bmg, stone.brickWall().get(), brickTex);

        if (stone.crackedBricks() != null) {
            cubeAllBlock(bmg, stone.crackedBricks().get(), blockTex("cracked_" + fam + "_bricks"));
        }
        if (stone.pillar() != null) {
            pillarBlock(bmg, stone.pillar().get(), blockTex(fam + "_pillar_side"), blockTex(fam + "_pillar_top"));
        }
        cubeAllBlock(bmg, stone.chiseled().get(), blockTex("chiseled_" + fam));
    }

    private static Material blockTex(String name) {
        return new Material(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "blocks/" + name));
    }

    private static Material itemTex(String name) {
        return new Material(Identifier.fromNamespaceAndPath(Krasyrum.MODID, "item/" + name));
    }

    private static TextureMapping slabStairMapping(Material side, Material bottom, Material top) {
        return new TextureMapping()
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.BOTTOM, bottom)
                .put(TextureSlot.TOP, top);
    }

    private void cubeAllBlock(BlockModelGenerators bmg, Block block, Material tex) {
        Identifier model = ModelTemplates.CUBE_ALL.create(block, TextureMapping.cube(tex), bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        bmg.registerSimpleItemModel(block, model);
    }

    private void pillarBlock(BlockModelGenerators bmg, Block block, Material side, Material end) {
        TextureMapping mapping = TextureMapping.column(side, end);
        Identifier model = ModelTemplates.CUBE_COLUMN.create(block, mapping, bmg.modelOutput);
        ModelTemplates.CUBE_COLUMN_HORIZONTAL.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createAxisAlignedPillarBlock(block, BlockModelGenerators.plainVariant(model)));
        bmg.registerSimpleItemModel(block, model);
    }

    private void stairsBlock(BlockModelGenerators bmg, Block block, Material all) {
        stairsBlock(bmg, block, all, all, all);
    }

    private void stairsBlock(BlockModelGenerators bmg, Block block, Material side, Material bottom, Material top) {
        TextureMapping mapping = slabStairMapping(side, bottom, top);
        Identifier inner = ModelTemplates.STAIRS_INNER.create(block, mapping, bmg.modelOutput);
        Identifier straight = ModelTemplates.STAIRS_STRAIGHT.create(block, mapping, bmg.modelOutput);
        Identifier outer = ModelTemplates.STAIRS_OUTER.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createStairs(
                block,
                BlockModelGenerators.plainVariant(inner),
                BlockModelGenerators.plainVariant(straight),
                BlockModelGenerators.plainVariant(outer)
        ));
        bmg.registerSimpleItemModel(block, straight);
    }

    private void slabBlock(BlockModelGenerators bmg, Block block, Block fullBlock, Material all) {
        slabBlock(bmg, block, fullBlock, all, all, all);
    }

    private void slabBlock(BlockModelGenerators bmg, Block block, Block fullBlock, Material side, Material bottom, Material top) {
        TextureMapping mapping = slabStairMapping(side, bottom, top);
        Identifier bottomModel = ModelTemplates.SLAB_BOTTOM.create(block, mapping, bmg.modelOutput);
        Identifier topModel = ModelTemplates.SLAB_TOP.create(block, mapping, bmg.modelOutput);
        Identifier fullModel = ModelLocationUtils.getModelLocation(fullBlock);
        bmg.blockStateOutput.accept(BlockModelGenerators.createSlab(
                block,
                BlockModelGenerators.plainVariant(bottomModel),
                BlockModelGenerators.plainVariant(topModel),
                BlockModelGenerators.plainVariant(fullModel)
        ));
        bmg.registerSimpleItemModel(block, bottomModel);
    }

    private void wallBlock(BlockModelGenerators bmg, Block block, Material wallTex) {
        TextureMapping mapping = TextureMapping.singleSlot(TextureSlot.WALL, wallTex);
        Identifier post = ModelTemplates.WALL_POST.create(block, mapping, bmg.modelOutput);
        Identifier lowSide = ModelTemplates.WALL_LOW_SIDE.create(block, mapping, bmg.modelOutput);
        Identifier tallSide = ModelTemplates.WALL_TALL_SIDE.create(block, mapping, bmg.modelOutput);
        Identifier inv = ModelTemplates.WALL_INVENTORY.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createWall(
                block,
                BlockModelGenerators.plainVariant(post),
                BlockModelGenerators.plainVariant(lowSide),
                BlockModelGenerators.plainVariant(tallSide)
        ));
        bmg.registerSimpleItemModel(block, inv);
    }

    private void fenceBlock(BlockModelGenerators bmg, Block block, Material tex) {
        TextureMapping mapping = TextureMapping.defaultTexture(tex);
        Identifier post = ModelTemplates.FENCE_POST.create(block, mapping, bmg.modelOutput);
        Identifier side = ModelTemplates.FENCE_SIDE.create(block, mapping, bmg.modelOutput);
        Identifier inv = ModelTemplates.FENCE_INVENTORY.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createFence(
                block,
                BlockModelGenerators.plainVariant(post),
                BlockModelGenerators.plainVariant(side)
        ));
        bmg.registerSimpleItemModel(block, inv);
    }

    private void fenceGateBlock(BlockModelGenerators bmg, Block block, Material tex) {
        TextureMapping mapping = TextureMapping.defaultTexture(tex);
        Identifier closed = ModelTemplates.FENCE_GATE_CLOSED.create(block, mapping, bmg.modelOutput);
        Identifier open = ModelTemplates.FENCE_GATE_OPEN.create(block, mapping, bmg.modelOutput);
        Identifier wallClosed = ModelTemplates.FENCE_GATE_WALL_CLOSED.create(block, mapping, bmg.modelOutput);
        Identifier wallOpen = ModelTemplates.FENCE_GATE_WALL_OPEN.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createFenceGate(
                block,
                BlockModelGenerators.plainVariant(open),
                BlockModelGenerators.plainVariant(closed),
                BlockModelGenerators.plainVariant(wallOpen),
                BlockModelGenerators.plainVariant(wallClosed),
                true
        ));
        bmg.registerSimpleItemModel(block, closed);
    }

    private void buttonBlock(BlockModelGenerators bmg, Block block, Material tex) {
        TextureMapping mapping = TextureMapping.defaultTexture(tex);
        Identifier normal = ModelTemplates.BUTTON.create(block, mapping, bmg.modelOutput);
        Identifier pressed = ModelTemplates.BUTTON_PRESSED.create(block, mapping, bmg.modelOutput);
        Identifier inv = ModelTemplates.BUTTON_INVENTORY.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createButton(
                block,
                BlockModelGenerators.plainVariant(normal),
                BlockModelGenerators.plainVariant(pressed)
        ));
        bmg.registerSimpleItemModel(block, inv);
    }

    private void pressurePlateBlock(BlockModelGenerators bmg, Block block, Material tex) {
        TextureMapping mapping = TextureMapping.defaultTexture(tex);
        Identifier up = ModelTemplates.PRESSURE_PLATE_UP.create(block, mapping, bmg.modelOutput);
        Identifier down = ModelTemplates.PRESSURE_PLATE_DOWN.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createPressurePlate(
                block,
                BlockModelGenerators.plainVariant(up),
                BlockModelGenerators.plainVariant(down)
        ));
        bmg.registerSimpleItemModel(block, up);
    }

    private void doorBlock(BlockModelGenerators bmg, Block block, String name) {
        TextureMapping mapping = TextureMapping.door(blockTex(name + "_top"), blockTex(name + "_bottom"));
        MultiVariant bl = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_BOTTOM_LEFT.create(block, mapping, bmg.modelOutput));
        MultiVariant blo = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_BOTTOM_LEFT_OPEN.create(block, mapping, bmg.modelOutput));
        MultiVariant br = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_BOTTOM_RIGHT.create(block, mapping, bmg.modelOutput));
        MultiVariant bro = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_BOTTOM_RIGHT_OPEN.create(block, mapping, bmg.modelOutput));
        MultiVariant tl = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_TOP_LEFT.create(block, mapping, bmg.modelOutput));
        MultiVariant tlo = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_TOP_LEFT_OPEN.create(block, mapping, bmg.modelOutput));
        MultiVariant tr = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_TOP_RIGHT.create(block, mapping, bmg.modelOutput));
        MultiVariant tro = BlockModelGenerators.plainVariant(ModelTemplates.DOOR_TOP_RIGHT_OPEN.create(block, mapping, bmg.modelOutput));
        bmg.blockStateOutput.accept(BlockModelGenerators.createDoor(block, bl, blo, br, bro, tl, tlo, tr, tro));
        registerFlatItem(bmg, block.asItem(), itemTex(name));
    }

    private void trapdoorBlock(BlockModelGenerators bmg, Block block, Material tex) {
        TextureMapping mapping = TextureMapping.defaultTexture(tex);
        Identifier top = ModelTemplates.TRAPDOOR_TOP.create(block, mapping, bmg.modelOutput);
        Identifier bottom = ModelTemplates.TRAPDOOR_BOTTOM.create(block, mapping, bmg.modelOutput);
        Identifier open = ModelTemplates.TRAPDOOR_OPEN.create(block, mapping, bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createTrapdoor(
                block,
                BlockModelGenerators.plainVariant(top),
                BlockModelGenerators.plainVariant(bottom),
                BlockModelGenerators.plainVariant(open)
        ));
        bmg.registerSimpleItemModel(block, bottom);
    }

    private void carpetBlock(BlockModelGenerators bmg, Block block, Material tex) {
        Identifier model = ModelTemplates.CARPET.create(block, TextureMapping.singleSlot(TextureSlot.WOOL, tex), bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        bmg.registerSimpleItemModel(block, model);
    }

    private void lanternBlock(BlockModelGenerators bmg, Block block, String name) {
        TextureMapping mapping = TextureMapping.singleSlot(TextureSlot.LANTERN, blockTex(name));
        MultiVariant standing = BlockModelGenerators.plainVariant(ModelTemplates.LANTERN.create(block, mapping, bmg.modelOutput));
        MultiVariant hanging = BlockModelGenerators.plainVariant(ModelTemplates.HANGING_LANTERN.create(block, mapping, bmg.modelOutput));
        bmg.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(BlockModelGenerators.createBooleanModelDispatch(BlockStateProperties.HANGING, hanging, standing)));
        registerFlatItem(bmg, block.asItem(), itemTex(name));
    }

    private void torchBlock(BlockModelGenerators bmg, Block standing, Block wall, String name) {
        Material tex = blockTex(name);
        TextureMapping mapping = TextureMapping.torch(tex);
        bmg.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                standing,
                BlockModelGenerators.plainVariant(ModelTemplates.TORCH.create(standing, mapping, bmg.modelOutput))
        ));
        bmg.blockStateOutput.accept(MultiVariantGenerator.dispatch(
                        wall,
                        BlockModelGenerators.plainVariant(ModelTemplates.WALL_TORCH.create(wall, mapping, bmg.modelOutput))
                ).with(BlockModelGenerators.ROTATION_TORCH));
        registerFlatItem(bmg, standing.asItem(), tex);
    }

    private void crossBlock(BlockModelGenerators bmg, Block block, String name) {
        crossBlockWithTex(bmg, block, name, true);
    }

    private void crossBlockWithTex(BlockModelGenerators bmg, Block block, String texName, boolean withItem) {
        Material tex = blockTex(texName);
        Identifier model = ModelTemplates.CROSS.create(block, TextureMapping.cross(tex), bmg.modelOutput);
        bmg.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        if (withItem) {
            registerFlatItem(bmg, block.asItem(), tex);
        }
    }

    private void crystalClusterBlock(BlockModelGenerators bmg, Block block, String name) {
        Material tex = blockTex(name);
        Identifier model = ModelTemplates.CROSS.create(block, TextureMapping.cross(tex), bmg.modelOutput);
        bmg.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                .with(BlockModelGenerators.ROTATIONS_COLUMN_WITH_FACING));
        registerFlatItem(bmg, block.asItem(), tex);
    }

    private void registerFlatItem(BlockModelGenerators bmg, Item item, Material texture) {
        Identifier itemModel = ModelTemplates.FLAT_ITEM.create(
                ModelLocationUtils.getModelLocation(item),
                TextureMapping.layer0(texture),
                bmg.modelOutput
        );
        bmg.registerSimpleItemModel(item, itemModel);
    }
}
