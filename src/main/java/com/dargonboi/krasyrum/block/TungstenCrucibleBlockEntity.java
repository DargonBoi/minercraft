package com.dargonboi.krasyrum.block;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.util.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class TungstenCrucibleBlockEntity extends BlockEntity {

    public static final int FORGE_TICKS = 160;

    private ItemStack inputStack = ItemStack.EMPTY;
    private ItemStack outputStack = ItemStack.EMPTY;
    private int progress = 0;

    public TungstenCrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUNGSTEN_CRUCIBLE.get(), pos, state);
    }

    @Nullable
    public static Item getForgedIngot(Item purified) {
        for (Map.Entry<String, String> e : FORGE_MAP.entrySet()) {
            if (Krasyrum.ITEMMAP.get(e.getKey()).get() == purified) {
                return Krasyrum.ITEMMAP.get(e.getValue()).get();
            }
        }
        return null;
    }

    public static final Map<String, String> FORGE_MAP = Map.of(
            "purified_blue_nanitarium", "blue_nanitarium_ingot",
            "purified_red_nanitarium", "red_nanitarium_ingot",
            "purified_veranium", "veranium_ingot",
            "purified_therium", "therium_ingot",
            "purified_tungsten", "tungsten_ingot"
    );

    public boolean isHeated(Level level) {
        BlockState below = level.getBlockState(this.worldPosition.below());
        return below.is(Blocks.LAVA)
                || below.is(Blocks.MAGMA_BLOCK)
                || below.is(Krasyrum.BLOCKMAP.get("krasyrum_magma").get());
    }

    public boolean tryInsert(ItemStack incoming) {
        if (incoming.isEmpty()) {
            return false;
        }
        Item result = getForgedIngot(incoming.getItem());
        if (result == null) {
            return false;
        }
        if (this.inputStack.isEmpty()) {
            int moved = Math.min(incoming.getCount(), incoming.getMaxStackSize());
            this.inputStack = incoming.split(moved);
            setChanged();
            return true;
        }
        if (this.inputStack.is(incoming.getItem()) && this.inputStack.getCount() < this.inputStack.getMaxStackSize()) {
            int space = this.inputStack.getMaxStackSize() - this.inputStack.getCount();
            int moved = Math.min(space, incoming.getCount());
            this.inputStack.grow(moved);
            incoming.shrink(moved);
            setChanged();
            return true;
        }
        return false;
    }

    public boolean handleEmptyHandInteract(Player player) {
        if (!this.outputStack.isEmpty()) {
            giveOrDrop(player, this.outputStack.copy());
            this.outputStack = ItemStack.EMPTY;
            setChanged();
            return true;
        }
        if (!this.inputStack.isEmpty()) {
            giveOrDrop(player, this.inputStack.copy());
            this.inputStack = ItemStack.EMPTY;
            this.progress = 0;
            setChanged();
            return true;
        }
        return false;
    }

    private void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public void dropContents(Level level) {
        if (!this.inputStack.isEmpty()) {
            Containers.dropItemStack(level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), this.inputStack);
            this.inputStack = ItemStack.EMPTY;
        }
        if (!this.outputStack.isEmpty()) {
            Containers.dropItemStack(level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), this.outputStack);
            this.outputStack = ItemStack.EMPTY;
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null) {
            dropContents(this.level);
        }
        super.preRemoveSideEffects(pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TungstenCrucibleBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean heated = be.isHeated(level);
        Item resultItem = be.inputStack.isEmpty() ? null : getForgedIngot(be.inputStack.getItem());
        boolean canOutput = resultItem != null && (be.outputStack.isEmpty()
                || (be.outputStack.is(resultItem) && be.outputStack.getCount() < be.outputStack.getMaxStackSize()));
        boolean active = heated && canOutput;

        if (state.getValue(TungstenCrucibleBlock.LIT) != active) {
            level.setBlock(pos, state.setValue(TungstenCrucibleBlock.LIT, active), 3);
        }

        if (!active) {
            if (be.progress > 0 && !heated) {
                be.progress = Math.max(0, be.progress - 1);
                be.setChanged();
            }
            return;
        }

        be.progress++;
        if (be.progress % 18 == 0) {
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                    2, 0.22, 0.08, 0.22, 0.01);
        }
        if (be.progress % 30 == 0) {
            serverLevel.sendParticles(ParticleTypes.LAVA,
                    pos.getX() + 0.5, pos.getY() + 0.62, pos.getZ() + 0.5,
                    1, 0.18, 0.05, 0.18, 0.02);
        }

        if (be.progress >= FORGE_TICKS) {
            be.progress = 0;
            be.inputStack.shrink(1);
            if (be.inputStack.isEmpty()) {
                be.inputStack = ItemStack.EMPTY;
            }
            if (be.outputStack.isEmpty()) {
                be.outputStack = new ItemStack(resultItem, 1);
            } else {
                be.outputStack.grow(1);
            }
            be.setChanged();

            serverLevel.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.6F, 0.9F + serverLevel.getRandom().nextFloat() * 0.25F);
            serverLevel.sendParticles(ModParticles.STEAM_MIST.get(),
                    pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5,
                    3, 0.16, 0.10, 0.16, 0.02);

            // Auto-pop forged ingots once the queue finishes (or output is full) so in-world play feels snappy
            if (be.inputStack.isEmpty() || be.outputStack.getCount() >= be.outputStack.getMaxStackSize()) {
                ItemStack toPop = be.outputStack.copy();
                be.outputStack = ItemStack.EMPTY;
                be.setChanged();
                ItemEntity dropped = new ItemEntity(serverLevel, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, toPop);
                dropped.setDeltaMovement((serverLevel.getRandom().nextDouble() - 0.5) * 0.06, 0.22, (serverLevel.getRandom().nextDouble() - 0.5) * 0.06);
                serverLevel.addFreshEntity(dropped);
                serverLevel.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.45F, 0.8F);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.inputStack.isEmpty()) {
            output.store("input", ItemStack.OPTIONAL_CODEC, this.inputStack);
        }
        if (!this.outputStack.isEmpty()) {
            output.store("output", ItemStack.OPTIONAL_CODEC, this.outputStack);
        }
        output.putInt("progress", this.progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.inputStack = input.read("input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.outputStack = input.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.progress = input.getIntOr("progress", 0);
    }
}
