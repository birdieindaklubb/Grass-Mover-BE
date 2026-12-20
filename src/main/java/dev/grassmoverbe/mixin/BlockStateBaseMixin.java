package dev.grassmoverbe.mixin;

import dev.grassmoverbe.FoliageProfile;
import dev.grassmoverbe.OffsetGrid;
import dev.grassmoverbe.OffsetSession;
import dev.grassmoverbe.OffsetSteps;
import dev.grassmoverbe.OffsetVersionRange;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateBaseMixin {
    @Shadow protected abstract BlockState asState();

    @Unique private FoliageProfile grassMoverBE$profile;

    @Unique
    private FoliageProfile grassMoverBE$profile() {
        FoliageProfile profile = grassMoverBE$profile;
        if (profile == null) {
            profile = FoliageProfile.forState(asState());
            grassMoverBE$profile = profile;
        }
        return profile;
    }

    @Inject(method = "getOffset", at = @At("HEAD"), cancellable = true)
    private void grassMoverBE$model(BlockPos pos, CallbackInfoReturnable<Vec3> callback) {
        OffsetSession session = OffsetSession.forModel();
        if (session == null) {
            return;
        }
        FoliageProfile profile = grassMoverBE$profile();
        if (profile != FoliageProfile.VANILLA) {
            BlockState state = asState();
            OffsetVersionRange range = OffsetSession.versionRange();
            OffsetGrid grid = profile.grid(range);
            callback.setReturnValue(profile.modelOffset(state, pos, session.steps(profile, state, pos, grid, range), grid));
        }
    }

    @Inject(method = "hasOffsetFunction", at = @At("HEAD"), cancellable = true)
    private void grassMoverBE$coralFanOffset(CallbackInfoReturnable<Boolean> callback) {
        if (OffsetSession.forModel() != null && grassMoverBE$profile() == FoliageProfile.CORAL_FAN) {
            callback.setReturnValue(true);
        }
    }

    @Inject(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void grassMoverBE$selection(BlockGetter world, BlockPos pos, CollisionContext context,
        CallbackInfoReturnable<VoxelShape> callback) {
        OffsetSession session = OffsetSession.forShape(world);
        if (session == null) {
            return;
        }
        FoliageProfile profile = grassMoverBE$profile();
        if (profile != FoliageProfile.VANILLA) {
            BlockState state = asState();
            OffsetVersionRange range = OffsetSession.versionRange();
            OffsetGrid grid = profile.grid(range);
            VoxelShape shape = profile.selectionShape(state, session.steps(profile, state, pos, grid, range), grid);
            if (shape != null) {
                callback.setReturnValue(shape);
            }
        }
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void grassMoverBE$cachedCollision(BlockGetter world, BlockPos pos,
        CallbackInfoReturnable<VoxelShape> callback) {
        grassMoverBE$collision(world, pos, callback);
    }

    @Inject(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"), cancellable = true)
    private void grassMoverBE$contextCollision(BlockGetter world, BlockPos pos, CollisionContext context,
        CallbackInfoReturnable<VoxelShape> callback) {
        grassMoverBE$collision(world, pos, callback);
    }

    @Inject(method = "getVisualShape", at = @At("HEAD"), cancellable = true)
    private void grassMoverBE$cameraCollision(BlockGetter world, BlockPos pos, CollisionContext context,
        CallbackInfoReturnable<VoxelShape> callback) {
        grassMoverBE$collision(world, pos, callback);
    }

    @Unique
    private void grassMoverBE$collision(BlockGetter world, BlockPos pos,
        CallbackInfoReturnable<VoxelShape> callback) {
        OffsetSession session = OffsetSession.forShape(world);
        if (session == null) {
            return;
        }
        FoliageProfile profile = grassMoverBE$profile();
        if (profile.hasSolidCollision()) {
            BlockState state = asState();
            OffsetVersionRange range = OffsetSession.versionRange();
            OffsetGrid grid = profile.grid(range);
            OffsetSteps steps = session.steps(profile, state, pos, grid, range);
            callback.setReturnValue(profile.collisionShape(state, steps, grid));
        }
    }
}
