package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FungusBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<FungusBlock> CODEC = simpleCodec(FungusBlock::new);

    public FungusBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    public static void applyStepEffects(Level level, Entity entity) {
        if (entity instanceof LivingEntity livingEntity) {
            livingEntity.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 500, 2), livingEntity);
            livingEntity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 500, 2), livingEntity);
            livingEntity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 2), livingEntity);
            livingEntity.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 100, 2), livingEntity);
            livingEntity.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), livingEntity);
            livingEntity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 2), livingEntity);
        }

        if (level instanceof ServerLevel serverLevel) {
            entity.hurtServer(serverLevel, serverLevel.damageSources().wither(), 2.0f);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        applyStepEffects(level, entity);
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }

        level.destroyBlock(pos, false);
        player.getInventory().add(new ItemStack(Krasyrum.BLOCKMAP.get("dark_fungus").get(), 1));
        return InteractionResult.SUCCESS;
    }

    private static final VoxelShape SHAPE_N = Shapes.join(Block.box(9, 6, 6, 14, 7, 11), Block.box(11, 0, 8, 12, 6, 9), BooleanOp.OR);
    private static final VoxelShape SHAPE_W = Shapes.join(Block.box(8, 0, 5, 9, 6, 6), Block.box(6, 6, 2, 11, 7, 7), BooleanOp.OR);
    private static final VoxelShape SHAPE_E = Shapes.join(Block.box(5, 6, 9, 10, 7, 14), Block.box(7, 0, 11, 8, 6, 12), BooleanOp.OR);
    private static final VoxelShape SHAPE_S = Shapes.join(Block.box(2, 6, 5, 7, 7, 10), Block.box(4, 0, 7, 5, 6, 8), BooleanOp.OR);

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction direction = state.getValue(FACING);
        return switch (direction) {
            case NORTH -> SHAPE_N;
            case SOUTH -> SHAPE_S;
            case WEST -> SHAPE_W;
            default -> SHAPE_E;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
