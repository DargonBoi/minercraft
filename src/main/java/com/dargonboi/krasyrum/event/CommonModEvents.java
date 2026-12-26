package com.dargonboi.krasyrum.event;

import com.dargonboi.krasyrum.Krasyrum;
import com.dargonboi.krasyrum.block.ModBlocks;
import com.dargonboi.krasyrum.charm.CharmHelper;
import com.dargonboi.krasyrum.command.KrasyrumCommands;
import com.dargonboi.krasyrum.datagen.ModBlockTagsProvider;
import com.dargonboi.krasyrum.fluid.ModFluidTypes;
import com.dargonboi.krasyrum.item.ModEffects;
import com.dargonboi.krasyrum.item.ModPotions;
import com.dargonboi.krasyrum.util.ModAttachments;
import com.dargonboi.krasyrum.util.ModParticles;
import com.dargonboi.krasyrum.world.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.Optional;

@EventBusSubscriber(modid = Krasyrum.MODID)
public class CommonModEvents {

    public static final ResourceKey<DamageType> BOILING_WATER_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "boiling_water")
    );

    public static final ResourceKey<DamageType> SULFURIC_ACID_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(Krasyrum.MODID, "sulfuric_acid")
    );

    private static final int SCALD_DELAY_TICKS = 100; // 5 seconds
    private static final int SCALD_INTERVAL_TICKS = 20; // 1 second
    private static final float SCALD_DAMAGE = 2.0F; // 1 heart
    private static final int ACID_DELAY_TICKS = 10; // 0.5 seconds
    private static final int ACID_INTERVAL_TICKS = 15; // 0.75 seconds
    private static final float ACID_DAMAGE = 3.0F; // 1.5 hearts
    private static final int FOOD_COOK_TICKS = 200; // ~10 seconds
    private static final int SUPERHEAT_THRESHOLD_TICKS = 40;
    private static final int SUPERHEATED_DURATION_TICKS = 200;
    private static final int AUTO_QUENCH_TICKS = 50;
    private static final int AUTO_QUENCH_TICKS_PACKED = 38;       // ~25% faster on packed_thermal_ice
    private static final int AUTO_QUENCH_TICKS_PRESSURIZED = 30;  // ~40% faster on pressurized_thermal_ice
    private static final int ACID_WASH_THRESHOLD_TICKS = 60;

    private static final Map<String, String> RAW_TO_CRUSHED = Map.of(
            "raw_blue_nanitarium", "crushed_blue_nanitarium",
            "raw_red_nanitarium", "crushed_red_nanitarium",
            "raw_veranium", "crushed_veranium",
            "raw_therium", "crushed_therium",
            "raw_tungsten", "crushed_tungsten"
    );

    private static final Map<String, String> RAW_TO_SHARD = Map.of(
            "raw_blue_nanitarium", "blue_nanitarium_shard",
            "raw_red_nanitarium", "red_nanitarium_shard",
            "raw_veranium", "veranium_shard",
            "raw_therium", "therium_shard"
    );

    private static final Map<String, String> CRUSHED_TO_PURIFIED = Map.of(
            "crushed_blue_nanitarium", "purified_blue_nanitarium",
            "crushed_red_nanitarium", "purified_red_nanitarium",
            "crushed_veranium", "purified_veranium",
            "crushed_therium", "purified_therium",
            "crushed_tungsten", "purified_tungsten"
    );

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        KrasyrumCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        CharmHelper.applyModifiers(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        CharmHelper.applyModifiers(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        CharmHelper.applyModifiers(event.getEntity());
    }

    @SubscribeEvent
    public static void onPickupXp(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !CharmHelper.hasTheriumConduit(player)) {
            return;
        }
        int baseXp = event.getOrb().getValue();
        int boosted = CharmHelper.computeBoostedXp(baseXp, player.getRandom());
        if (boosted != baseXp) {
            event.getOrb().setValue(boosted);
        }
    }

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
            handleLivingAcidTick(serverLevel, living);
        } else if (event.getEntity() instanceof ItemEntity itemEntity) {
            handleItemCookingTick(serverLevel, itemEntity);
            handleItemThermalShockTick(serverLevel, itemEntity);
            handleItemAcidWashTick(serverLevel, itemEntity);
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

    private static void handleLivingAcidTick(ServerLevel level, LivingEntity living) {
        if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
            living.setData(ModAttachments.SULFURIC_ACID_TICKS.get(), 0);
            return;
        }

        boolean inAcid = living.isInFluidType(ModFluidTypes.SULFURIC_ACID_FLUID_TYPE.get());
        int ticks = living.getData(ModAttachments.SULFURIC_ACID_TICKS.get());

        if (!inAcid) {
            if (ticks > 0) {
                living.setData(ModAttachments.SULFURIC_ACID_TICKS.get(), 0);
            }
            return;
        }

        ticks++;
        living.setData(ModAttachments.SULFURIC_ACID_TICKS.get(), ticks);

        if (ticks >= ACID_DELAY_TICKS && (ticks - ACID_DELAY_TICKS) % ACID_INTERVAL_TICKS == 0) {
            DamageSource acidSource = level.damageSources().source(SULFURIC_ACID_DAMAGE);
            living.hurtServer(level, acidSource, ACID_DAMAGE);
            level.sendParticles(ModParticles.ACID_MIST.get(),
                    living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(),
                    4, 0.22, 0.20, 0.22, 0.02);
            level.playSound(null, living.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.28F, 1.9F);
        }
    }

    private static boolean isHeatSourceBlock(BlockState state) {
        return state.is(Blocks.MAGMA_BLOCK)
                || state.is(Krasyrum.BLOCKMAP.get("krasyrum_magma").get())
                || state.getFluidState().is(FluidTags.LAVA);
    }

    private static boolean isThermalIce(BlockState state) {
        return state.is(ModBlockTagsProvider.THERMAL_ICE);
    }

    private static int autoQuenchThresholdFor(BlockState here, BlockState below) {
        BlockState iceState = isThermalIce(below) ? below : (isThermalIce(here) ? here : null);
        if (iceState != null) {
            if (iceState.is(Krasyrum.BLOCKMAP.get("pressurized_thermal_ice").get())) {
                return AUTO_QUENCH_TICKS_PRESSURIZED;
            }
            if (iceState.is(Krasyrum.BLOCKMAP.get("packed_thermal_ice").get())) {
                return AUTO_QUENCH_TICKS_PACKED;
            }
        }
        return AUTO_QUENCH_TICKS;
    }

    private static boolean isVanillaIce(BlockState state) {
        return state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
    }

    private static boolean isAdjacentToHeat(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (isHeatSourceBlock(level.getBlockState(pos.relative(d)))) {
                return true;
            }
        }
        return false;
    }

    private static String matchMapKey(Map<String, String> map, Item item) {
        for (String key : map.keySet()) {
            var holder = Krasyrum.ITEMMAP.get(key);
            if (holder != null && holder.isBound() && holder.get() == item) {
                return key;
            }
        }
        return null;
    }

    private static void handleItemThermalShockTick(ServerLevel level, ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        String rawKey = matchMapKey(RAW_TO_CRUSHED, stack.getItem());
        if (rawKey == null) {
            return;
        }

        BlockPos pos = itemEntity.blockPosition();
        BlockPos belowPos = pos.below();
        BlockState here = level.getBlockState(pos);
        BlockState below = level.getBlockState(belowPos);
        if (!below.canOcclude() && !isVanillaIce(below) && !isHeatSourceBlock(below)) {
            BlockState further = level.getBlockState(belowPos.below());
            if (isVanillaIce(further) || isHeatSourceBlock(further) || isThermalIce(further)) {
                belowPos = belowPos.below();
                below = further;
            }
        }

        boolean onThermalIce = isThermalIce(below) || isThermalIce(here);
        boolean onVanillaIce = isVanillaIce(below) || isVanillaIce(here);
        boolean inVanillaWater = here.getFluidState().is(FluidTags.WATER)
                && !itemEntity.isInFluidType(ModFluidTypes.BOILING_WATER_FLUID_TYPE.get());
        boolean touchingHeat = isHeatSourceBlock(here) || isHeatSourceBlock(below) || isAdjacentToHeat(level, pos);

        int heatTicks = itemEntity.getData(ModAttachments.SUPERHEAT_TICKS.get());
        int superRemain = itemEntity.getData(ModAttachments.SUPERHEATED_REMAINING.get());
        int quenchTicks = itemEntity.getData(ModAttachments.QUENCH_TICKS.get());

        // Step 1: Superheating
        if (touchingHeat && !onThermalIce && !onVanillaIce && !inVanillaWater) {
            heatTicks++;
            if (heatTicks >= SUPERHEAT_THRESHOLD_TICKS) {
                superRemain = SUPERHEATED_DURATION_TICKS;
                if (heatTicks % 10 == 0) {
                    level.sendParticles(ParticleTypes.FLAME,
                            itemEntity.getX(), itemEntity.getY() + 0.18, itemEntity.getZ(),
                            2, 0.12, 0.08, 0.12, 0.01);
                }
            }
            itemEntity.setData(ModAttachments.SUPERHEAT_TICKS.get(), heatTicks);
            itemEntity.setData(ModAttachments.SUPERHEATED_REMAINING.get(), superRemain);
            itemEntity.setData(ModAttachments.QUENCH_TICKS.get(), 0);
            return;
        }

        // Cool down timer while carrying superheated state
        if (superRemain > 0) {
            superRemain--;
            if (superRemain % 12 == 0) {
                level.sendParticles(ParticleTypes.SMALL_FLAME,
                        itemEntity.getX(), itemEntity.getY() + 0.16, itemEntity.getZ(),
                        1, 0.10, 0.06, 0.10, 0.01);
            }
            itemEntity.setData(ModAttachments.SUPERHEATED_REMAINING.get(), superRemain);
        }

        // Auto-quench if sitting on #krasyrum:thermal_ice / vanilla ice right next to lava/magma
        boolean autoQuenchReady = false;
        if ((onThermalIce || onVanillaIce) && isAdjacentToHeat(level, belowPos)) {
            int threshold = onThermalIce ? autoQuenchThresholdFor(here, below) : AUTO_QUENCH_TICKS;
            quenchTicks++;
            itemEntity.setData(ModAttachments.QUENCH_TICKS.get(), quenchTicks);
            if (quenchTicks >= threshold) {
                autoQuenchReady = true;
            }
        } else {
            if (quenchTicks > 0) {
                itemEntity.setData(ModAttachments.QUENCH_TICKS.get(), 0);
            }
        }

        if (superRemain <= 0 && !autoQuenchReady) {
            return;
        }

        // Stage 1A: Krasyrum Thermal Ice -> 1:1 crushed_*
        if (onThermalIce) {
            String crushedKey = RAW_TO_CRUSHED.get(rawKey);
            Item crushedItem = Krasyrum.ITEMMAP.get(crushedKey).get();
            itemEntity.setItem(new ItemStack(crushedItem, stack.getCount()));
            itemEntity.setData(ModAttachments.SUPERHEAT_TICKS.get(), 0);
            itemEntity.setData(ModAttachments.SUPERHEATED_REMAINING.get(), 0);
            itemEntity.setData(ModAttachments.QUENCH_TICKS.get(), 0);
            level.sendParticles(ModParticles.STEAM_MIST.get(),
                    itemEntity.getX(), itemEntity.getY() + 0.25, itemEntity.getZ(),
                    10, 0.22, 0.20, 0.22, 0.03);
            level.sendParticles(ParticleTypes.SPLASH,
                    itemEntity.getX(), itemEntity.getY() + 0.22, itemEntity.getZ(),
                    6, 0.18, 0.15, 0.18, 0.04);
            level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.6F, 1.35F);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.5F, 1.6F);
            return;
        }

        // Stage 1B: Pre-Krasyrum vanilla water / ice -> 1..2 *_shard per raw ore (safe overflow splitting!)
        if (onVanillaIce || inVanillaWater) {
            String shardKey = RAW_TO_SHARD.get(rawKey);
            if (shardKey == null) {
                return; // Tungsten requires Thermal Ice for full crushing
            }
            Item shardItem = Krasyrum.ITEMMAP.get(shardKey).get();
            int totalShards = 0;
            for (int i = 0; i < stack.getCount(); i++) {
                totalShards += 1 + level.getRandom().nextInt(2);
            }
            int firstStack = Math.min(totalShards, 64);
            itemEntity.setItem(new ItemStack(shardItem, firstStack));
            int remaining = totalShards - firstStack;
            while (remaining > 0) {
                int chunk = Math.min(remaining, 64);
                ItemEntity extra = new ItemEntity(level, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), new ItemStack(shardItem, chunk));
                extra.setDeltaMovement((level.getRandom().nextDouble() - 0.5) * 0.08, 0.14, (level.getRandom().nextDouble() - 0.5) * 0.08);
                level.addFreshEntity(extra);
                remaining -= chunk;
            }
            itemEntity.setData(ModAttachments.SUPERHEAT_TICKS.get(), 0);
            itemEntity.setData(ModAttachments.SUPERHEATED_REMAINING.get(), 0);
            itemEntity.setData(ModAttachments.QUENCH_TICKS.get(), 0);
            level.sendParticles(ModParticles.STEAM_MIST.get(),
                    itemEntity.getX(), itemEntity.getY() + 0.25, itemEntity.getZ(),
                    6, 0.18, 0.15, 0.18, 0.03);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.55F, 1.5F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, 0.5F, 1.25F);
        }
    }

    private static void handleItemAcidWashTick(ServerLevel level, ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            return;
        }
        String crushedKey = matchMapKey(CRUSHED_TO_PURIFIED, stack.getItem());
        if (crushedKey == null) {
            return;
        }
        if (!itemEntity.isInFluidType(ModFluidTypes.SULFURIC_ACID_FLUID_TYPE.get())) {
            if (itemEntity.getData(ModAttachments.ACID_WASH_TICKS.get()) > 0) {
                itemEntity.setData(ModAttachments.ACID_WASH_TICKS.get(), 0);
            }
            return;
        }

        int ticks = itemEntity.getData(ModAttachments.ACID_WASH_TICKS.get()) + 1;
        itemEntity.setData(ModAttachments.ACID_WASH_TICKS.get(), ticks);

        if (ticks % 10 == 0) {
            level.sendParticles(ModParticles.ACID_MIST.get(),
                    itemEntity.getX(), itemEntity.getY() + 0.22, itemEntity.getZ(),
                    2, 0.14, 0.10, 0.14, 0.02);
            level.sendParticles(ParticleTypes.BUBBLE_POP,
                    itemEntity.getX(), itemEntity.getY() + 0.18, itemEntity.getZ(),
                    2, 0.12, 0.08, 0.12, 0.02);
        }

        if (ticks >= ACID_WASH_THRESHOLD_TICKS) {
            String purifiedKey = CRUSHED_TO_PURIFIED.get(crushedKey);
            Item purifiedItem = Krasyrum.ITEMMAP.get(purifiedKey).get();
            itemEntity.setItem(new ItemStack(purifiedItem, stack.getCount()));
            itemEntity.setData(ModAttachments.ACID_WASH_TICKS.get(), 0);
            level.sendParticles(ModParticles.ACID_MIST.get(),
                    itemEntity.getX(), itemEntity.getY() + 0.25, itemEntity.getZ(),
                    6, 0.18, 0.15, 0.18, 0.03);
            level.playSound(null, itemEntity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.45F, 1.85F);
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
