package dev.grassmoverbe;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

public final class LegacyFoliageSprites implements SpriteSource {
    public static final ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath("grassmoverbe", "legacy_foliage");
    public static final MapCodec<LegacyFoliageSprites> CODEC = MapCodec.unit(new LegacyFoliageSprites());

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> TEXTURES = List.of(
        "short_grass", "fern", "dandelion", "dead_bush", "blue_orchid", "allium", "azure_bluet", "poppy",
        "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy",
        "tall_grass_bottom", "tall_grass_top", "large_fern_bottom", "large_fern_top", "lilac_bottom", "lilac_top",
        "rose_bush_bottom", "rose_bush_top", "peony_bottom", "peony_top", "sunflower_bottom", "sunflower_top",
        "sunflower_front", "sunflower_back"
    );

    @Override
    public MapCodec<LegacyFoliageSprites> codec() {
        return CODEC;
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        Pack pack = Minecraft.getInstance().getResourcePackRepository().getPack("programmer_art");
        if (pack == null) {
            LOGGER.warn("GrassMoverBE could not find Programmer Art. The oldest preset will use the active foliage textures.");
            return;
        }
        try (PackResources art = pack.open()) {
            for (String texture : TEXTURES) {
                String path = "block/" + texture;
                var source = art.getResource(PackType.CLIENT_RESOURCES,
                    ResourceLocation.withDefaultNamespace("textures/" + path + ".png"));
                if (source != null) {
                    try (var stream = source.get()) {
                        byte[] bytes = stream.readAllBytes();
                        output.add(legacyId(path), new Resource(art, () -> new ByteArrayInputStream(bytes)));
                    } catch (IOException failure) {
                        LOGGER.warn("GrassMoverBE could not load the classic {} sprite", texture, failure);
                    }
                }
            }
        }
    }

    static TextureAtlasSprite find(TextureAtlasSprite original) {
        ResourceLocation id = original.contents().name();
        ResourceLocation atlasId = Sheets.BLOCKS_MAPPER.sheet();
        if (!id.getNamespace().equals("minecraft") || !original.atlasLocation().equals(atlasId)) {
            return original;
        }
        ResourceLocation legacyId = legacyId(id.getPath());
        if (!(Minecraft.getInstance().getTextureManager().getTexture(atlasId) instanceof TextureAtlas atlas)) {
            return original;
        }
        TextureAtlasSprite legacy = atlas.getSprite(legacyId);
        return legacy.contents().name().equals(legacyId) ? legacy : original;
    }

    private static ResourceLocation legacyId(String path) {
        return ResourceLocation.fromNamespaceAndPath("grassmoverbe", "legacy/" + path);
    }
}
