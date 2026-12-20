package dev.grassmoverbe;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.SimpleModelWrapper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public enum FoliageAppearance {
    UNCHANGED(false, false),
    NARROW(false, false),
    NARROW_MIRRORED(false, true),
    NARROW_CLASSIC(true, true);

    private static final float NARROW_SCALE = 0.36f / 0.45f;
    private static final float EPSILON = 0.0001f;
    private final boolean classicArtwork;
    private final boolean mirrorBackFaces;

    FoliageAppearance(boolean classicArtwork, boolean mirrorBackFaces) {
        this.classicArtwork = classicArtwork;
        this.mirrorBackFaces = mirrorBackFaces;
    }

    public static FoliageAppearance forState(BlockState state, OffsetVersionRange range) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals("minecraft")) {
            return UNCHANGED;
        }
        String path = id.getPath();
        return switch (FoliageProfile.forBlock(id)) {
            case SPIKE -> NARROW;
            case SHORT_GRASS, FLOWER, BAMBOO_SAPLING -> plantAppearance(range);
            case DOUBLE_PLANT -> path.equals("pitcher_plant") ? UNCHANGED : plantAppearance(range);
            default -> path.equals("dead_bush") || path.endsWith("_sapling") ? plantAppearance(range) : UNCHANGED;
        };
    }

    private static FoliageAppearance plantAppearance(OffsetVersionRange range) {
        if (range.usesLegacyArtwork()) {
            return NARROW_CLASSIC;
        }
        return range.usesLegacyCrossFaces() ? NARROW_MIRRORED : NARROW;
    }

    public BlockStateModel wrap(BlockStateModel model) {
        return this == UNCHANGED ? model : new HistoricalModel(model);
    }

    private final class HistoricalModel implements BlockStateModel {
        private final BlockStateModel original;
        private final ConcurrentMap<BlockModelPart, BlockModelPart> parts = new ConcurrentHashMap<>();

        private HistoricalModel(BlockStateModel original) {
            this.original = original;
        }

        @Override
        public void collectParts(RandomSource random, List<BlockModelPart> output) {
            int first = output.size();
            original.collectParts(random, output);
            for (int i = first; i < output.size(); i++) {
                output.set(i, parts.computeIfAbsent(output.get(i), FoliageAppearance.this::reshape));
            }
        }

        @Override
        public TextureAtlasSprite particleIcon() {
            return sprite(original.particleIcon());
        }
    }

    private BlockModelPart reshape(BlockModelPart part) {
        var quads = new QuadCollection.Builder();
        for (BakedQuad quad : part.getQuads(null)) {
            quads.addUnculledFace(reshape(quad));
        }
        for (Direction side : Direction.values()) {
            for (BakedQuad quad : part.getQuads(side)) {
                quads.addCulledFace(side, reshape(quad));
            }
        }
        return new SimpleModelWrapper(quads.build(), part.useAmbientOcclusion(), sprite(part.particleIcon()));
    }

    private BakedQuad reshape(BakedQuad quad) {
        int[] source = quad.vertices();
        boolean cross = isDiagonalPlane(source);
        boolean mirror = cross && mirrorBackFaces && facesNorth(source);
        TextureAtlasSprite oldSprite = quad.sprite();
        TextureAtlasSprite newSprite = sprite(oldSprite);
        if (!cross && newSprite == oldSprite) {
            return quad;
        }
        int[] vertices = source.clone();
        for (int i = 0; i < vertices.length; i += FaceBakery.VERTEX_INT_SIZE) {
            if (cross) {
                vertices[i] = narrow(vertices[i]);
                vertices[i + 2] = narrow(vertices[i + 2]);
            }
            if (mirror || newSprite != oldSprite) {
                int uIndex = i + FaceBakery.UV_INDEX;
                float u = oldSprite.getUOffset(coord(vertices, uIndex));
                float v = oldSprite.getVOffset(coord(vertices, uIndex + 1));
                vertices[uIndex] = Float.floatToRawIntBits(newSprite.getU(mirror ? 1 - u : u));
                vertices[uIndex + 1] = Float.floatToRawIntBits(newSprite.getV(v));
            }
        }
        return new BakedQuad(vertices, quad.tintIndex(), quad.direction(), newSprite, quad.shade(), quad.lightEmission());
    }

    private TextureAtlasSprite sprite(TextureAtlasSprite original) {
        return classicArtwork ? LegacyFoliageSprites.find(original) : original;
    }

    private static int narrow(int coordinate) {
        return Float.floatToRawIntBits(0.5f + (Float.intBitsToFloat(coordinate) - 0.5f) * NARROW_SCALE);
    }

    private static boolean isDiagonalPlane(int[] vertices) {
        float x = coord(vertices, 0);
        float y = coord(vertices, 1);
        float z = coord(vertices, 2);
        boolean positive = true;
        boolean negative = true;
        boolean spansX = false;
        boolean spansY = false;
        for (int i = FaceBakery.VERTEX_INT_SIZE; i < vertices.length; i += FaceBakery.VERTEX_INT_SIZE) {
            float dx = coord(vertices, i) - x;
            float dz = coord(vertices, i + 2) - z;
            positive &= Math.abs(dx - dz) < EPSILON;
            negative &= Math.abs(dx + dz) < EPSILON;
            spansX |= Math.abs(dx) >= EPSILON;
            spansY |= Math.abs(coord(vertices, i + 1) - y) >= EPSILON;
        }
        return spansX && spansY && (positive || negative);
    }

    private static boolean facesNorth(int[] vertices) {
        // The older renderer reused the south-facing texture on the back of each plane.
        int second = FaceBakery.VERTEX_INT_SIZE;
        int third = second * 2;
        float x = coord(vertices, 0);
        float y = coord(vertices, 1);
        return (coord(vertices, second) - x) * (coord(vertices, third + 1) - y)
            < (coord(vertices, second + 1) - y) * (coord(vertices, third) - x);
    }

    private static float coord(int[] vertices, int index) {
        return Float.intBitsToFloat(vertices[index]);
    }
}
