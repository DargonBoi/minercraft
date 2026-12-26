package com.dargonboi.krasyrum.client.model;

import com.dargonboi.krasyrum.Krasyrum;
import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Full 3D coplanar NeoForge 26.1.2 block state model for full-cube Krasyrum terrain
 * and geothermal vent blocks.
 *
 * <p>For each exposed face {@code F} (air, water, boiling water, or non-occluding blocks in
 * front of {@code F}), only the 8 coplanar full-block neighbors lying in {@code F}'s exact
 * plane whose own face {@code F} is also exposed may contribute an overlay. Non-full covers
 * (such as {@code steam_moss}) and cross-elevation steps are never bridged.
 */
public class HotspotOverlayBlockStateModel implements DynamicBlockStateModel {

    private static final Quadrant[] Y_QUADRANTS = {
            Quadrant.R0,
            Quadrant.R90,
            Quadrant.R180,
            Quadrant.R270
    };

    private static final Direction[] ALL_FACES = Direction.values(); // D, U, N, S, W, E

    private static final Direction[][] FACE_EDGES = new Direction[6][4];
    private static final ModelState[][] FACE_ROTATIONS = new ModelState[6][4];

    static {
        initOrientationTables();
    }

    private static void initOrientationTables() {
        List<OctahedralGroup> properRotations = new ArrayList<>(24);
        boolean[] seen = new boolean[OctahedralGroup.values().length];
        ArrayDeque<OctahedralGroup> queue = new ArrayDeque<>();
        OctahedralGroup[] generators = {
                OctahedralGroup.BLOCK_ROT_X_90,
                OctahedralGroup.BLOCK_ROT_Y_90,
                OctahedralGroup.BLOCK_ROT_Z_90
        };
        queue.add(OctahedralGroup.IDENTITY);
        seen[OctahedralGroup.IDENTITY.ordinal()] = true;
        while (!queue.isEmpty()) {
            OctahedralGroup g = queue.poll();
            properRotations.add(g);
            for (OctahedralGroup gen : generators) {
                OctahedralGroup next = g.compose(gen);
                if (!seen[next.ordinal()]) {
                    seen[next.ordinal()] = true;
                    queue.add(next);
                }
            }
        }

        Map<Direction, Map<Direction, OctahedralGroup>> byFaceEdge = new EnumMap<>(Direction.class);
        for (Direction f : ALL_FACES) {
            byFaceEdge.put(f, new EnumMap<>(Direction.class));
        }
        for (OctahedralGroup g : properRotations) {
            byFaceEdge.get(g.rotate(Direction.UP)).put(g.rotate(Direction.NORTH), g);
        }

        for (Direction face : ALL_FACES) {
            Map<Direction, OctahedralGroup> edgeMap = byFaceEdge.get(face);
            Direction canonicalEdge0;
            if (face.getAxis().isHorizontal()) {
                canonicalEdge0 = Direction.UP;
            } else if (face == Direction.UP) {
                canonicalEdge0 = Direction.NORTH;
            } else {
                canonicalEdge0 = Direction.SOUTH;
            }

            OctahedralGroup baseGroup = edgeMap.get(canonicalEdge0);
            Direction[] edges = {
                    baseGroup.rotate(Direction.NORTH),
                    baseGroup.rotate(Direction.EAST),
                    baseGroup.rotate(Direction.SOUTH),
                    baseGroup.rotate(Direction.WEST)
            };
            int fi = face.ordinal();
            for (int slot = 0; slot < 4; slot++) {
                FACE_EDGES[fi][slot] = edges[slot];
                FACE_ROTATIONS[fi][slot] = BlockModelRotation.get(edgeMap.get(edges[slot]));
            }
        }
    }

    /**
     * Ordered Krasyrum blending priority hierarchy across full-cube terrain and vent blocks
     * (highest priority bleeds onto lower priority).
     */
    public enum BlendMaterial {
        REIBEDITE(0, 0, "krasyrum_stone", false),
        FUMAROLE(0, 0, "fumarole", false),
        COBBLED_REIBEDITE(1, 1, "krasyrum_cobblestone", true),
        GEYSER(1, 1, "geyser", false),
        VOLCANIC_SLATE(2, 2, "volcanic_slate", true),
        SPORE_CRUSTED_SLATE(3, 3, "spore_crusted_slate", true),
        KARST_SLATE(4, 4, "karst_slate", true),
        WEATHERED_ASHSTONE(5, 5, "weathered_ashstone", true),
        THERMAL_SILT(6, 6, "thermal_silt", true),
        KRASYRUM_SAND(7, 7, "krasyrum_sand", true),
        SULFUR_REIBEDITE(8, 8, "sulfur_crusted_reibedite", true),
        KRASYRUM_MAGMA(9, 9, "krasyrum_magma", true),
        MARBLE(10, 10, "marble", true),
        WEATHERED_ALABASTER(11, 11, "weathered_alabaster", true),
        TRAVERTINE(12, 12, "travertine", true),
        WITHERED_OVERGROWN_REIBEDITE(13, 13, "withered_overgrown_reibedite", true),
        MYCELIAL_PEAT(14, 14, "mycelial_peat", true),
        OCHRE_CRUST(15, 15, "ochre_microbial_crust", true),
        RUST_CRUST(16, 16, "rust_microbial_crust", true),
        OVERGROWN_REIBEDITE(17, 17, "overgrown_krasyrum_stone", true),
        CRIMSON_FOREST_LOAM(18, 18, "crimson_forest_loam", true),
        KARST_MOSS(19, 19, "karst_moss", true),
        FROST_CRUSTED_SLATE(20, 20, "frost_crusted_slate", true),
        AMBER_VEINED_SLATE(21, 21, "amber_veined_slate", true),
        MIRROR_SLATE(22, 22, "mirror_slate", true),
        PRISMATIC_CRYSTAL_BLOCK(23, 23, "prismatic_crystal_block", true),
        ACID_SINTER(24, 24, "acid_sinter", true);

        public static final int COUNT = values().length;
        public static final BlendMaterial[] VALUES = values();

        private final int priority;
        private final int receiveTier;
        private final String blockId;
        private final boolean canEmit;
        private final int emitterCode; // 1..9 for emitting materials, 0 otherwise
        private final Identifier edgeModelId;
        private final Identifier cornerModelId;

        BlendMaterial(int priority, int receiveTier, String blockId, boolean canEmit) {
            this.priority = priority;
            this.receiveTier = receiveTier;
            this.blockId = blockId;
            this.canEmit = canEmit;
            this.emitterCode = canEmit ? priority : 0;
            this.edgeModelId = Identifier.fromNamespaceAndPath(Krasyrum.MODID, "block/" + blockId + "_overlay_edge");
            this.cornerModelId = Identifier.fromNamespaceAndPath(Krasyrum.MODID, "block/" + blockId + "_overlay_corner");
        }

        public static @Nullable BlendMaterial byIdOrBase(Optional<String> explicitId, Identifier baseModelId) {
            String target = explicitId.orElseGet(() -> {
                String path = baseModelId.getPath();
                return path.startsWith("block/") ? path.substring("block/".length()) : path;
            });
            for (BlendMaterial mat : VALUES) {
                if (mat.blockId.equals(target)) {
                    return mat;
                }
            }
            return null;
        }
    }

    private static volatile @Nullable Map<Block, BlendMaterial> blockLookupCache;
    private static volatile @Nullable BlendMaterial[] emitterByCodeCache;

    private static Map<Block, BlendMaterial> getBlockLookup() {
        Map<Block, BlendMaterial> cached = blockLookupCache;
        if (cached != null) {
            return cached;
        }
        Map<Block, BlendMaterial> built = new IdentityHashMap<>();
        BlendMaterial[] byCode = new BlendMaterial[32];
        for (BlendMaterial mat : BlendMaterial.VALUES) {
            DeferredBlock<? extends Block> holder = Krasyrum.BLOCKMAP.get(mat.blockId);
            if (holder != null && holder.isBound()) {
                built.put(holder.get(), mat);
            }
            if (mat.emitterCode > 0) {
                byCode[mat.emitterCode] = mat;
            }
        }
        emitterByCodeCache = byCode;
        blockLookupCache = built;
        return built;
    }

    private static @Nullable BlendMaterial emitterFromCode(int code) {
        BlendMaterial[] arr = emitterByCodeCache;
        if (arr == null) {
            getBlockLookup();
            arr = emitterByCodeCache;
        }
        return (code > 0 && code < arr.length) ? arr[code] : null;
    }

    /**
     * Compact immutable geometry key storing random top rotation plus all 6 faces
     * (4 edges × 5 bits + 4 corners × 5 bits = 40 bits per face, supporting up to 31 emitters).
     */
    private record GeometryKey(int baseRot, long f0, long f1, long f2, long f3, long f4, long f5) {
        long getFaceKey(int faceOrdinal) {
            return switch (faceOrdinal) {
                case 0 -> this.f0;
                case 1 -> this.f1;
                case 2 -> this.f2;
                case 3 -> this.f3;
                case 4 -> this.f4;
                default -> this.f5;
            };
        }
    }

    private final @Nullable BlendMaterial selfMaterial;
    private final boolean randomTopRotation;
    private final BlockStateModelPart[] baseVariants;
    private final BlockStateModelPart[][][] edgeParts;   // [materialOrdinal][faceOrdinal][slot]
    private final BlockStateModelPart[][][] cornerParts; // [materialOrdinal][faceOrdinal][slot]
    private final Material.Baked particleMaterial;
    @BakedQuad.MaterialFlags
    private final int materialFlags;

    private HotspotOverlayBlockStateModel(
            @Nullable BlendMaterial selfMaterial,
            boolean randomTopRotation,
            BlockStateModelPart[] baseVariants,
            BlockStateModelPart[][][] edgeParts,
            BlockStateModelPart[][][] cornerParts
    ) {
        this.selfMaterial = selfMaterial;
        this.randomTopRotation = randomTopRotation;
        this.baseVariants = baseVariants;
        this.edgeParts = edgeParts;
        this.cornerParts = cornerParts;
        this.particleMaterial = baseVariants[0].particleMaterial();

        int flags = baseVariants[0].materialFlags();
        flags = accumulateFlags(flags, edgeParts);
        flags = accumulateFlags(flags, cornerParts);
        this.materialFlags = flags;
    }

    private static int accumulateFlags(int flags, BlockStateModelPart[][][] table) {
        for (BlockStateModelPart[][] byFace : table) {
            if (byFace == null) continue;
            for (BlockStateModelPart[] bySlot : byFace) {
                if (bySlot == null) continue;
                for (BlockStateModelPart part : bySlot) {
                    if (part != null) flags |= part.materialFlags();
                }
            }
        }
        return flags;
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        if (level == null || level == BlockAndTintGetter.EMPTY) {
            return -1;
        }
        return computeGeometryKey(level, pos, state);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        if (level == null || level == BlockAndTintGetter.EMPTY) {
            parts.add(this.baseVariants[0]);
            return;
        }

        GeometryKey key = computeGeometryKey(level, pos, state);
        parts.add(this.baseVariants[key.baseRot()]);

        if (this.selfMaterial == null || !state.canOcclude()) {
            return;
        }

        for (int fi = 0; fi < 6; fi++) {
            long faceKey = key.getFaceKey(fi);
            if (faceKey == 0L) {
                continue;
            }
            for (int slot = 0; slot < 4; slot++) {
                int edgeCode = (int) ((faceKey >>> (slot * 5)) & 0x1FL);
                if (edgeCode != 0) {
                    BlendMaterial mat = emitterFromCode(edgeCode);
                    if (mat != null) {
                        BlockStateModelPart part = this.edgeParts[mat.ordinal()][fi][slot];
                        if (part != null) {
                            parts.add(part);
                        }
                    }
                }

                int cornerCode = (int) ((faceKey >>> (20 + slot * 5)) & 0x1FL);
                if (cornerCode != 0) {
                    BlendMaterial mat = emitterFromCode(cornerCode);
                    if (mat != null) {
                        BlockStateModelPart part = this.cornerParts[mat.ordinal()][fi][slot];
                        if (part != null) {
                            parts.add(part);
                        }
                    }
                }
            }
        }
    }

    private GeometryKey computeGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        int baseRot = this.baseVariants.length > 1 ? hashVariant(pos, this.baseVariants.length) : 0;
        if (this.selfMaterial == null || !state.canOcclude()) {
            return new GeometryKey(baseRot, 0L, 0L, 0L, 0L, 0L, 0L);
        }

        Map<Block, BlendMaterial> lookup = getBlockLookup();
        int selfReceive = this.selfMaterial.receiveTier;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos frontCursor = new BlockPos.MutableBlockPos();

        long[] faceKeys = new long[6];
        for (int fi = 0; fi < 6; fi++) {
            Direction face = ALL_FACES[fi];
            // Face is exposed whenever air, water, boiling water, or non-occluding block sits in front of it
            if (level.getBlockState(frontCursor.set(pos).move(face)).canOcclude()) {
                continue;
            }
            faceKeys[fi] = computeCoplanarFaceKey(level, pos, face, selfReceive, lookup, cursor, frontCursor);
        }

        return new GeometryKey(baseRot, faceKeys[0], faceKeys[1], faceKeys[2], faceKeys[3], faceKeys[4], faceKeys[5]);
    }

    /**
     * Evaluates strictly the 8 direct coplanar neighbors in {@code face}'s exact plane.
     * A neighbor only bleeds if it is a full occluding block AND its own {@code face} is also exposed.
     */
    private static long computeCoplanarFaceKey(
            BlockAndTintGetter level,
            BlockPos pos,
            Direction face,
            int selfReceive,
            Map<Block, BlendMaterial> lookup,
            BlockPos.MutableBlockPos cursor,
            BlockPos.MutableBlockPos frontCursor
    ) {
        int fi = face.ordinal();
        Direction[] edges = FACE_EDGES[fi];

        int[] edgeCode = new int[4];
        int[] edgePrio = new int[4];

        for (int slot = 0; slot < 4; slot++) {
            cursor.set(pos).move(edges[slot]);
            BlendMaterial adjMat = mutuallyExposedEmitter(level, cursor, frontCursor, face, selfReceive, lookup);
            if (adjMat != null) {
                edgeCode[slot] = adjMat.emitterCode;
                edgePrio[slot] = adjMat.priority;
            }
        }

        long key = 0L;
        for (int slot = 0; slot < 4; slot++) {
            if (edgeCode[slot] != 0) {
                key |= ((long) edgeCode[slot]) << (slot * 5);
            }

            Direction prevDir = edges[(slot + 3) & 3];
            cursor.set(pos).move(edges[slot]).move(prevDir);
            BlendMaterial diagMat = mutuallyExposedEmitter(level, cursor, frontCursor, face, selfReceive, lookup);
            if (diagMat != null) {
                int adjPrioA = edgePrio[slot];
                int adjPrioB = edgePrio[(slot + 3) & 3];
                if (adjPrioA < diagMat.priority && adjPrioB < diagMat.priority) {
                    key |= ((long) diagMat.emitterCode) << (20 + slot * 5);
                }
            }
        }
        return key;
    }

    private static @Nullable BlendMaterial mutuallyExposedEmitter(
            BlockAndTintGetter level,
            BlockPos neighborPos,
            BlockPos.MutableBlockPos frontCursor,
            Direction face,
            int selfReceive,
            Map<Block, BlendMaterial> lookup
    ) {
        BlockState neighborState = level.getBlockState(neighborPos);
        // Only full occluding blocks participate (keeps non-full covers like steam_moss separate)
        if (!neighborState.canOcclude()) {
            return null;
        }
        BlendMaterial neighborMat = lookup.get(neighborState.getBlock());
        if (neighborMat == null || !neighborMat.canEmit || neighborMat.priority <= selfReceive) {
            return null;
        }
        // Neighbor's own face F must also be exposed (flush coplanar surface, zero step/ledge wrapping)
        if (level.getBlockState(frontCursor.set(neighborPos).move(face)).canOcclude()) {
            return null;
        }
        return neighborMat;
    }

    private static int hashVariant(BlockPos pos, int variantCount) {
        long h = Mth.getSeed(pos.getX(), pos.getY(), pos.getZ());
        return Math.floorMod((int) (h ^ (h >>> 16) ^ (h >>> 32)), variantCount);
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.particleMaterial;
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return this.particleMaterial;
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags() {
        return this.materialFlags;
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return this.materialFlags;
    }

    public record Unbaked(
            Identifier base,
            List<Identifier> altBases,
            Optional<String> material,
            boolean randomTopRotation,
            boolean randomFlip
    ) implements CustomUnbakedBlockStateModel {

        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
                Identifier.CODEC.listOf().optionalFieldOf("alt_bases", List.of()).forGetter(Unbaked::altBases),
                Codec.STRING.optionalFieldOf("material").forGetter(Unbaked::material),
                Codec.BOOL.optionalFieldOf("random_top_rotation", true).forGetter(Unbaked::randomTopRotation),
                Codec.BOOL.optionalFieldOf("random_flip", false).forGetter(Unbaked::randomFlip)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return MAP_CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(this.base);
            for (Identifier alt : this.altBases) {
                resolver.markDependency(alt);
            }
            BlendMaterial selfMat = BlendMaterial.byIdOrBase(this.material, this.base);
            int selfReceive = selfMat != null ? selfMat.receiveTier : Integer.MAX_VALUE;
            for (BlendMaterial mat : BlendMaterial.VALUES) {
                if (mat.canEmit && mat.priority > selfReceive) {
                    resolver.markDependency(mat.edgeModelId);
                    resolver.markDependency(mat.cornerModelId);
                }
            }
        }

        @Override
        public BlockStateModel bake(ModelBaker modelBakery) {
            BlendMaterial selfMat = BlendMaterial.byIdOrBase(this.material, this.base);
            int selfReceive = selfMat != null ? selfMat.receiveTier : Integer.MAX_VALUE;

            List<Identifier> baseModels = new ArrayList<>(1 + this.altBases.size());
            baseModels.add(this.base);
            baseModels.addAll(this.altBases);

            int yCount = this.randomTopRotation ? 4 : 1;
            int flipCount = this.randomFlip ? 2 : 1;
            BlockStateModelPart[] baseVariants = new BlockStateModelPart[baseModels.size() * yCount * flipCount];
            int idx = 0;
            for (Identifier modelId : baseModels) {
                for (int f = 0; f < flipCount; f++) {
                    Quadrant xRot = f == 0 ? Quadrant.R0 : Quadrant.R180;
                    for (int i = 0; i < yCount; i++) {
                        ModelState rotState = Variant.SimpleModelState.DEFAULT.withX(xRot).withY(Y_QUADRANTS[i]).asModelState();
                        baseVariants[idx++] = SimpleModelWrapper.bake(modelBakery, modelId, rotState);
                    }
                }
            }

            BlockStateModelPart[][][] edgeParts = new BlockStateModelPart[BlendMaterial.COUNT][][];
            BlockStateModelPart[][][] cornerParts = new BlockStateModelPart[BlendMaterial.COUNT][][];

            for (BlendMaterial mat : BlendMaterial.VALUES) {
                if (mat.canEmit && mat.priority > selfReceive) {
                    int m = mat.ordinal();
                    edgeParts[m] = new BlockStateModelPart[6][4];
                    cornerParts[m] = new BlockStateModelPart[6][4];
                    for (int fi = 0; fi < 6; fi++) {
                        for (int slot = 0; slot < 4; slot++) {
                            ModelState rotState = FACE_ROTATIONS[fi][slot];
                            edgeParts[m][fi][slot] = SimpleModelWrapper.bake(modelBakery, mat.edgeModelId, rotState);
                            cornerParts[m][fi][slot] = SimpleModelWrapper.bake(modelBakery, mat.cornerModelId, rotState);
                        }
                    }
                }
            }

            return new HotspotOverlayBlockStateModel(selfMat, this.randomTopRotation, baseVariants, edgeParts, cornerParts);
        }
    }
}
