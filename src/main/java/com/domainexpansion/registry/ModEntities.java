package com.domainexpansion.registry;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import com.domainexpansion.DomainExpansionMod;
import com.domainexpansion.entity.ShadowConstructEntity;

public class ModEntities {
    public static final EntityType<ShadowConstructEntity> SHADOW_CONSTRUCT = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(DomainExpansionMod.MOD_ID, "shadow_construct"),
            EntityType.Builder.create(ShadowConstructEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6f, 1.95f)
                    .build()
    );

    public static void register() {
        FabricDefaultAttributeRegistry.register(SHADOW_CONSTRUCT, ShadowConstructEntity.createShadowAttributes());
    }
}
