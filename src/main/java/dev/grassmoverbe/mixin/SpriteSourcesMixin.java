package dev.grassmoverbe.mixin;

import com.mojang.serialization.MapCodec;
import dev.grassmoverbe.LegacyFoliageSprites;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteSources.class)
abstract class SpriteSourcesMixin {
    @Shadow @Final private static ExtraCodecs.LateBoundIdMapper<ResourceLocation, MapCodec<? extends SpriteSource>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void grassMoverBE$registerLegacyFoliage(CallbackInfo callback) {
        ID_MAPPER.put(LegacyFoliageSprites.TYPE, LegacyFoliageSprites.CODEC);
    }
}
