package com.dargonboi.krasyrum.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class StrippablePillarBlock extends RotatedPillarBlock {

    public static final MapCodec<StrippablePillarBlock> CODEC = simpleCodec(StrippablePillarBlock::new);
    private static final Map<Block, Supplier<? extends Block>> STRIPPABLES = new IdentityHashMap<>();

    public StrippablePillarBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static void registerStrippable(Block log, Supplier<? extends Block> stripped) {
        STRIPPABLES.put(log, stripped);
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.AXE_STRIP && context.getItemInHand().canPerformAction(itemAbility)) {
            Supplier<? extends Block> stripped = STRIPPABLES.get(this);
            if (stripped != null) {
                return stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }
}
