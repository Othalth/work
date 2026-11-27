package com.domainexpansion.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.domainexpansion.domain.DomainManager;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @ModifyVariable(method = "setHealth", at = @At("HEAD"), argsOnly = true)
    private float domainExpansion$clampPerfectionHealth(float health) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.getWorld().isClient && health < 10.0f && DomainManager.isPerfectionProtectedVictim(self)) {
            return 10.0f;
        }
        return health;
    }
}
