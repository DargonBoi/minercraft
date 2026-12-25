package com.dargonboi.krasyrum.world.feature.hotspot;

import net.minecraft.util.RandomSource;

/**
 * Weighted size tiers shared by Krasyrum hotspot features:
 * Small (43%), Medium (40%), Large (14%), Extra Large (3%).
 */
public enum HotspotSizeTier {
    SMALL(43),
    MEDIUM(40),
    LARGE(14),
    EXTRA_LARGE(3);

    private static final int TOTAL_WEIGHT = 43 + 40 + 14 + 3;
    private final int weight;

    HotspotSizeTier(int weight) {
        this.weight = weight;
    }

    public int weight() {
        return weight;
    }

    public static HotspotSizeTier roll(RandomSource random) {
        int pick = random.nextInt(TOTAL_WEIGHT);
        int cumulative = 0;
        for (HotspotSizeTier tier : values()) {
            cumulative += tier.weight;
            if (pick < cumulative) {
                return tier;
            }
        }
        return MEDIUM;
    }
}
