package com.domainexpansion.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import com.domainexpansion.domain.DomainManager;
import com.domainexpansion.domain.DomainType;

import java.util.List;

public class DomainOrbItem extends Item {
    private final DomainType domainType;

    public DomainOrbItem(Settings settings, DomainType domainType) {
        super(settings);
        this.domainType = domainType;
    }

    public DomainType getDomainType() {
        return domainType;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        if (!world.isClient) {
            world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.4f);
        }
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int elapsed = getMaxUseTime(stack, user) - remainingUseTicks;

        if (world.isClient) {
            double angle = elapsed * 0.45;
            double px = user.getX() + Math.cos(angle) * 0.9;
            double pz = user.getZ() + Math.sin(angle) * 0.9;
            world.addParticle(ParticleTypes.ENCHANT, px, user.getY() + 1.1, pz, 0.0, 0.05, 0.0);
            return;
        }

        if (elapsed >= domainType.getCastTicks() && user instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.stopUsingItem();
            if (!serverPlayer.getAbilities().creativeMode) {
                stack.decrement(1);
            }
            serverPlayer.getItemCooldownManager().set(this, 100);
            DomainManager.activateDomain((ServerWorld) world, serverPlayer, domainType);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("領域展開 · " + domainType.getJapaneseName()).formatted(Formatting.DARK_PURPLE));
        tooltip.add(Text.literal("Hold right-click to form hand-signs and manifest domain.").formatted(Formatting.GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }
}
