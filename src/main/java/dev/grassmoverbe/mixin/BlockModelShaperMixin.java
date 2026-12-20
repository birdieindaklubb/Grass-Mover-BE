package dev.grassmoverbe.mixin;

import dev.grassmoverbe.FoliageAppearance;
import dev.grassmoverbe.OffsetSession;
import dev.grassmoverbe.OffsetVersionRange;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockModelShaper.class)
abstract class BlockModelShaperMixin {
    @Unique private final ConcurrentMap<FoliageAppearance, ConcurrentMap<BlockStateModel, BlockStateModel>>
        grassMoverBE$historicalModels = new ConcurrentHashMap<>();

    @Inject(method = "getBlockModel", at = @At("RETURN"), cancellable = true)
    private void grassMoverBE$historicalModel(BlockState state, CallbackInfoReturnable<BlockStateModel> callback) {
        OffsetVersionRange range = OffsetSession.versionRange();
        if (!range.usesNarrowCrosses() || OffsetSession.forModel() == null) {
            return;
        }
        FoliageAppearance appearance = FoliageAppearance.forState(state, range);
        if (appearance != FoliageAppearance.UNCHANGED) {
            var models = grassMoverBE$historicalModels.computeIfAbsent(appearance, key -> new ConcurrentHashMap<>());
            callback.setReturnValue(models.computeIfAbsent(callback.getReturnValue(), appearance::wrap));
        }
    }

    @Inject(method = "replaceCache", at = @At("TAIL"))
    private void grassMoverBE$clearHistoricalModels(Map<BlockState, BlockStateModel> models, CallbackInfo callback) {
        grassMoverBE$historicalModels.clear();
    }
}
