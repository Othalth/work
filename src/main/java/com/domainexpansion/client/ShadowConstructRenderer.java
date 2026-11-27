package com.domainexpansion.client;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;
import com.domainexpansion.DomainExpansionMod;
import com.domainexpansion.entity.ShadowConstructEntity;

public class ShadowConstructRenderer extends BipedEntityRenderer<ShadowConstructEntity, BipedEntityModel<ShadowConstructEntity>> {
    private static final Identifier TEXTURE = Identifier.of(DomainExpansionMod.MOD_ID, "textures/entity/shadow_construct.png");

    public ShadowConstructRenderer(EntityRendererFactory.Context context) {
        super(context, new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public Identifier getTexture(ShadowConstructEntity entity) {
        return TEXTURE;
    }
}
