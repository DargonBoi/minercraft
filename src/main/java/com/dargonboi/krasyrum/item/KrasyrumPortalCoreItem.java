package com.dargonboi.krasyrum.item;

import com.dargonboi.krasyrum.world.portal.KrasyrumPortalShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Reusable dimensional igniter for Krasyrum Portal Frames (16 uses, fire-resistant).
 */
public class KrasyrumPortalCoreItem extends Item {

    public KrasyrumPortalCoreItem(Properties properties) {
        super(properties.durability(16).fireResistant());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        BlockPos targetPos = clickedPos.relative(context.getClickedFace());
        Player player = context.getPlayer();

        Optional<KrasyrumPortalShape> shapeOpt = KrasyrumPortalShape.findAnyEmptyShape(level, targetPos);
        if (shapeOpt.isEmpty()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            KrasyrumPortalShape shape = shapeOpt.get();
            shape.createPortalBlocks(serverLevel);

            BlockPos bl = shape.bottomLeft();
            double cx = bl != null ? bl.getX() + 0.5 : targetPos.getX() + 0.5;
            double cy = bl != null ? bl.getY() + shape.height() * 0.5 : targetPos.getY() + 0.5;
            double cz = bl != null ? bl.getZ() + 0.5 : targetPos.getZ() + 0.5;

            serverLevel.playSound(null, cx, cy, cz, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.55F, 1.25F);
            serverLevel.playSound(null, cx, cy, cz, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.65F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.PORTAL, cx, cy, cz, 36, 0.9, 1.1, 0.9, 0.35);
            serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy, cz, 18, 0.6, 0.9, 0.6, 0.15);

            if (player != null) {
                context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
