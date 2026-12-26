package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.fluid.ModFluids;
import com.dargonboi.krasyrum.util.item.ItemRegisters;
import com.dargonboi.krasyrum.util.item.ModRarities;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;

public class ModIngots {

    public static final DeferredItem<Item> BOILING_WATER_BUCKET = Krasyrum.ITEMS.registerItem("boiling_water_bucket",
            props -> new BucketItem(ModFluids.SOURCE_BOILING_WATER.get(),
                    props.craftRemainder(Items.BUCKET).stacksTo(1)));

    public static final DeferredItem<Item> SELENITE_SHARD = ItemRegisters.registerItem("selenite_shard", props -> props);

    public static final DeferredItem<Item> PRISMATIC_SHARD = ItemRegisters.registerItem("prismatic_shard", props -> props);

    public static void register() {
        ItemRegisters.registerItem("kyranium_handle", ModRarities::insane, true);
        ItemRegisters.registerItem("perfect_diamond");
        ItemRegisters.registerItem("compressed_netherite");
        ItemRegisters.registerItem("obsidian_shards");
        ItemRegisters.registerItem("partally_refined_obsidian", true);
        ItemRegisters.registerItem("refined_obsidian", true);
        ItemRegisters.registerItem("refined_obsidian_ingot", true);
    }
}
