package com.domainexpansion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import com.domainexpansion.client.ShadowConstructRenderer;
import com.domainexpansion.item.DomainOrbItem;
import com.domainexpansion.registry.ModEntities;

public class DomainExpansionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.SHADOW_CONSTRUCT, ShadowConstructRenderer::new);

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || !client.player.isUsingItem()) {
                return;
            }
            ItemStack active = client.player.getActiveItem();
            if (!(active.getItem() instanceof DomainOrbItem orb)) {
                return;
            }
            int usedTicks = orb.getMaxUseTime(active, client.player) - client.player.getItemUseTimeLeft();
            int castTicks = orb.getDomainType().getCastTicks();
            float progress = Math.min(1.0f, usedTicks / (float) castTicks);

            int width = drawContext.getScaledWindowWidth();
            int height = drawContext.getScaledWindowHeight();
            int barWidth = 160;
            int x = (width - barWidth) / 2;
            int y = height / 2 + 28;

            drawContext.fill(x - 1, y - 1, x + barWidth + 1, y + 6, 0xCC05070D);
            drawContext.fill(x, y, x + (int) (barWidth * progress), y + 5, orb.getDomainType().getHudColor());

            TextRenderer tr = client.textRenderer;
            Text label = Text.literal("領域展開 · " + orb.getDomainType().getJapaneseName());
            int textX = (width - tr.getWidth(label)) / 2;
            drawContext.drawTextWithShadow(tr, label, textX, y - 14, 0xFFF8FAFC);
        });
    }
}
