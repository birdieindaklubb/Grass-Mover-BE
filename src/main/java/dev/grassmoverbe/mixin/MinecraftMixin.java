package dev.grassmoverbe.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.grassmoverbe.GrassMoverBEClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Minecraft;startUseItem()V", ordinal = 0))
    private void grassMoverBE$onPress(Minecraft client, Operation<Void> vanilla) {
        if (!GrassMoverBEClient.handlePress(client)) {
            vanilla.call(client);
        }
    }

    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Minecraft;startUseItem()V", ordinal = 1))
    private void grassMoverBE$onHold(Minecraft client, Operation<Void> vanilla) {
        if (!GrassMoverBEClient.hasEditTarget(client)) {
            vanilla.call(client);
        }
    }
}
