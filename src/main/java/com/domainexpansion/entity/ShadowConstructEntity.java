package com.domainexpansion.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.world.World;

import java.util.UUID;

public class ShadowConstructEntity extends ZombieEntity {
    private UUID ownerUuid;

    public ShadowConstructEntity(EntityType<? extends ZombieEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createShadowAttributes() {
        return ZombieEntity.createZombieAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 24.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.33)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0);
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    @Override
    protected boolean burnsInDaylight() {
        return false;
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (ownerUuid != null && target.getUuid().equals(ownerUuid)) {
            return false;
        }
        if (target instanceof ShadowConstructEntity) {
            return false;
        }
        return super.canTarget(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient && this.age % 3 == 0) {
            this.getWorld().addParticle(
                    ParticleTypes.SMOKE,
                    this.getParticleX(0.5),
                    this.getRandomBodyY(),
                    this.getParticleZ(0.5),
                    0.0, 0.02, 0.0
            );
        }
    }
}
