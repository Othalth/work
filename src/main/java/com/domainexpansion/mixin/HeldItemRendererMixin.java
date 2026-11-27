package com.domainexpansion.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.domainexpansion.item.DomainOrbItem;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void domainExpansion$animateHandSign(
            AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack item,
            float equipProgress,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        if (player.isUsingItem() && player.getActiveHand() == hand && item.getItem() instanceof DomainOrbItem) {
            float elapsed = (item.getMaxUseTime(player) - player.getItemUseTimeLeft()) + tickDelta;
            float pull = Math.min(1.0f, elapsed / 10.0f);
            float tremor = MathHelper.sin(elapsed * 0.85f) * 0.025f * pull;

            // Pull orb inward toward center chest in a domain hand-sign gesture
            float side = hand == Hand.MAIN_HAND ? -1.0f : 1.0f;
            matrices.translate(side * 0.24f * pull, 0.14f * pull + tremor, -0.18f * pull);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -22.0f * pull));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 30.0f * pull));
        }
    }
}
