package com.dargonboi.krasyrum.event;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.item.ModEffects;
import com.dargonboi.krasyrum.item.ModPotions;
import com.dargonboi.krasyrum.util.ModAttachments;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.world.dimension.ModDimensions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Optional;

@EventBusSubscriber(modid = Krasyrum.MODID)
public class CommonModEvents {

    public static final ResourceKey<DamageType> BOILING_WATER_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "boiling_water")
    );

    private static final int SCALD_DELAY_TICKS = 100; // 5 seconds
    private static final int SCALD_INTERVAL_TICKS = 20; // 1 second
    private static final float SCALD_DAMAGE = 2.0F; // 1 heart
    private static final int FOOD_COOK_TICKS = 200; // ~10 seconds

    @SubscribeEvent
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder builder = event.getBuilder();
        builder.addMix(Potions.AWKWARD, Krasyrum.BLOCKMAP.get("dark_fungus").asItem(), ModPotions.THERMAL_INSULATION);
        builder.addMix(Potions.AWKWARD, Krasyrum.BLOCKMAP.get("dark_fungus_clump").asItem(), ModPotions.THERMAL_INSULATION);
        builder.addMix(ModPotions.THERMAL_INSULATION, Items.REDSTONE, ModPotions.LONG_THERMAL_INSULATION);

        builder.addMix(Potions.AWKWARD, ModBlocks.ORANGE_KRASYRUM_MUSHROOM.asItem(), ModPotions.RESISTANCE);
        builder.addMix(Potions.AWKWARD, ModBlocks.ORANGE_KRASYRUM_MUSHROOM_CLUMP.asItem(), ModPotions.RESISTANCE);
        builder.addMix(ModPotions.RESISTANCE, Items.REDSTONE, ModPotions.LONG_RESISTANCE);
        builder.addMix(ModPotions.RESISTANCE, Items.GLOWSTONE_DUST, ModPotions.STRONG_RESISTANCE);
    }

    private static boolean isVanillaEntity(EntityType<?> type) {
        Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return "minecraft".equals(key.getNamespace());
    }

    private static boolean isAllowedManualSpawn(EntitySpawnReason reason) {
        return reason == EntitySpawnReason.COMMAND
                || reason == EntitySpawnReason.SPAWN_ITEM_USE
                || reason == EntitySpawnReason.SPAWNER
                || reason == EntitySpawnReason.TRIAL_SPAWNER;
    }

    @SubscribeEvent
    public static void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (!event.getLevel().getLevel().dimension().equals(ModDimensions.KRASYRUM_KEY)) {
            return;
        }
        if (isVanillaEntity(event.getEntityType()) && !isAllowedManualSpawn(event.getSpawnType())) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!event.getLevel().getLevel().dimension().equals(ModDimensions.KRASYRUM_KEY)) {
            return;
        }
        if (isVanillaEntity(event.getEntity().getType()) && !isAllowedManualSpawn(event.getSpawnType())) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (event.getEntity() instanceof LivingEntity living) {
            handleLivingBoilingTick(serverLevel, living);
        } else if (event.getEntity() instanceof ItemEntity itemEntity) {
            handleItemCookingTick(serverLevel, itemEntity);
        }
    }

    private static void handleLivingBoilingTick(ServerLevel level, LivingEntity living) {
        if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
            living.setData(ModAttachments.BOILING_WATER_TICKS.get(), 0);
            return;
        }

        boolean inBoiling = living.isInFluidType(ModFluidTypes.BOILING_WATER_FLUID_TYPE.get());
        boolean protectedFromScald = living.hasEffect(ModEffects.THERMAL_INSULATION);
        int ticks = living.getData(ModAttachments.BOILING_WATER_TICKS.get());

        if (!inBoiling || protectedFromScald) {
            if (ticks > 0) {
                living.setData(ModAttachments.BOILING_WATER_TICKS.get(), Math.max(0, ticks - 2));
            }
            return;
        }

        ticks++;
        living.setData(ModAttachments.BOILING_WATER_TICKS.get(), ticks);

        if (ticks >= 80 && ticks <= SCALD_DELAY_TICKS && ticks % 10 == 0) {
            level.sendParticles(ModParticles.STEAM_MIST.get(),
                    living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
                    3, 0.25, 0.2, 0.25, 0.02);
            if (ticks == 80) {
                level.playSound(null, living.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.35F, 1.8F);
            }
        }

        if (ticks > SCALD_DELAY_TICKS && (ticks - SCALD_DELAY_TICKS) % SCALD_INTERVAL_TICKS == 1) {
            DamageSource scaldSource = level.damageSources().source(BOILING_WATER_DAMAGE);
            living.hurtServer(level, scaldSource, SCALD_DAMAGE);
            level.sendParticles(ModParticles.STEAM_MIST.get(),
                    living.getX(), living.getY() + living.getBbHeight() * 0.6, living.getZ(),
                    4, 0.2, 0.2, 0.2, 0.03);
        }
    }

    private static void handleItemCookingTick(ServerLevel level, ItemEntity itemEntity) {
        if (!itemEntity.isInFluidType(ModFluidTypes.BOILING_WATER_FLUID_TYPE.get())) {
            if (itemEntity.getData(ModAttachments.BOILING_WATER_TICKS.get()) > 0) {
                itemEntity.setData(ModAttachments.BOILING_WATER_TICKS.get(), 0);
            }
            return;
        }

        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty() || !stack.has(DataComponents.FOOD)) {
            return;
        }

        Optional<RecipeHolder<SmeltingRecipe>> recipeOpt = level.recipeAccess()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack.copyWithCount(1)), level);
        if (recipeOpt.isEmpty()) {
            return;
        }

        ItemStack cookedSingle = recipeOpt.get().value().assemble(new SingleRecipeInput(stack.copyWithCount(1)));
        if (cookedSingle.isEmpty() || !cookedSingle.has(DataComponents.FOOD)) {
            return;
        }

        int ticks = itemEntity.getData(ModAttachments.BOILING_WATER_TICKS.get()) + 1;
        itemEntity.setData(ModAttachments.BOILING_WATER_TICKS.get(), ticks);

        if (ticks % 15 == 0) {
            level.sendParticles(ParticleTypes.BUBBLE_POP,
                    itemEntity.getX(), itemEntity.getY() + 0.2, itemEntity.getZ(),
                    2, 0.12, 0.08, 0.12, 0.02);
        }

        if (ticks >= FOOD_COOK_TICKS) {
            int totalCount = Math.min(cookedSingle.getMaxStackSize(), cookedSingle.getCount() * stack.getCount());
            itemEntity.setItem(cookedSingle.copyWithCount(totalCount));
            itemEntity.setData(ModAttachments.BOILING_WATER_TICKS.get(), 0);
            level.sendParticles(ModParticles.STEAM_MIST.get(),
                    itemEntity.getX(), itemEntity.getY() + 0.25, itemEntity.getZ(),
                    6, 0.15, 0.15, 0.15, 0.03);
            level.playSound(null, itemEntity.blockPosition(), SoundEvents.LAVA_POP, SoundSource.NEUTRAL, 0.45F, 1.5F);
        }
    }
}
