package com.domainexpansion.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.domainexpansion.DomainExpansionMod;
import com.domainexpansion.registry.ModBlocks;

@Mixin(PersistentProjectileEntity.class)
public abstract class PersistentProjectileEntityMixin {
    @Inject(method = "onBlockHit", at = @At("HEAD"))
    private void domainExpansion$pierceBarrier(BlockHitResult blockHitResult, CallbackInfo ci) {
        if (!((Object) this instanceof TridentEntity trident)) {
            return;
        }
        World world = trident.getWorld();
        if (world.isClient) {
            return;
        }

        BlockPos hitPos = blockHitResult.getBlockPos();
        BlockState hitState = world.getBlockState(hitPos);
        if (!hitState.isOf(ModBlocks.DOMAIN_BARRIER) && !hitState.isOf(ModBlocks.DOMAIN_FLOOR)) {
            return;
        }

        ItemStack stack = trident.getItemStack();
        boolean hasDomainPiercing = stack.getEnchantments().getEnchantments().stream()
                .anyMatch(entry -> entry.matchesId(Identifier.of(DomainExpansionMod.MOD_ID, "domain_piercing")));

        if (!hasDomainPiercing) {
            return;
        }

        // Break the hit barrier block + 1 vertical neighbor so a player can enter or escape
        world.breakBlock(hitPos, false, trident.getOwner());
        BlockPos above = hitPos.up();
        if (world.getBlockState(above).isOf(ModBlocks.DOMAIN_BARRIER)) {
            world.breakBlock(above, false, trident.getOwner());
        }

        world.playSound(null, hitPos, SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 1.5f, 1.2f);
        if (world instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.ENCHANTED_HIT, hitPos.getX() + 0.5, hitPos.getY() + 0.5, hitPos.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.1);
        }

        // Rapidly consume trident durability: 5 uses total
        int damagePerUse = Math.max(1, (int) Math.ceil(stack.getMaxDamage() / (double) 5));
        stack.setDamage(stack.getDamage() + damagePerUse);
        if (stack.getDamage() >= stack.getMaxDamage()) {
            world.playSound(null, trident.getBlockPos(), SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 1.2f, 0.9f);
            stack.decrement(1);
            trident.discard();
        }
    }
}
