package com.domainexpansion.domain;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import com.domainexpansion.DomainExpansionMod;
import com.domainexpansion.registry.ModBlocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GoodnessHomeState extends PersistentState {
    public record SavedBlock(int dx, int dy, int dz, BlockState state, NbtCompound blockEntityNbt) {}

    private final Map<UUID, List<SavedBlock>> playerHomes = new HashMap<>();

    private static final Type<GoodnessHomeState> TYPE = new Type<>(
            GoodnessHomeState::new,
            GoodnessHomeState::fromNbt,
            null
    );

    public static GoodnessHomeState get(MinecraftServer server) {
        ServerWorld overworld = server.getWorld(World.OVERWORLD);
        if (overworld == null) {
            return new GoodnessHomeState();
        }
        return overworld.getPersistentStateManager().getOrCreate(TYPE, DomainExpansionMod.MOD_ID + "_goodness_homes");
    }

    public void saveHome(ServerWorld world, UUID owner, BlockPos center, int radius) {
        List<SavedBlock> captured = new ArrayList<>();
        for (int dx = -radius + 1; dx <= radius - 1; dx++) {
            for (int dy = 1; dy <= radius - 1; dy++) {
                for (int dz = -radius + 1; dz <= radius - 1; dz++) {
                    if (dx * dx + dy * dy + dz * dz >= (radius - 1) * (radius - 1)) {
                        continue;
                    }
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = world.getBlockState(pos);
                    if (state.isAir() || state.isOf(ModBlocks.DOMAIN_BARRIER) || state.isOf(ModBlocks.DOMAIN_FLOOR)) {
                        continue;
                    }
                    NbtCompound beNbt = null;
                    BlockEntity be = world.getBlockEntity(pos);
                    if (be != null) {
                        beNbt = be.createNbtWithIdentifyingData(world.getRegistryManager());
                    }
                    captured.add(new SavedBlock(dx, dy, dz, state, beNbt));
                }
            }
        }
        playerHomes.put(owner, captured);
        markDirty();
    }

    public List<SavedBlock> getHome(UUID owner) {
        return playerHomes.getOrDefault(owner, List.of());
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList ownersList = new NbtList();
        for (Map.Entry<UUID, List<SavedBlock>> entry : playerHomes.entrySet()) {
            NbtCompound ownerTag = new NbtCompound();
            ownerTag.putUuid("Owner", entry.getKey());
            NbtList blocksList = new NbtList();
            for (SavedBlock sb : entry.getValue()) {
                NbtCompound bTag = new NbtCompound();
                bTag.putInt("dx", sb.dx());
                bTag.putInt("dy", sb.dy());
                bTag.putInt("dz", sb.dz());
                bTag.put("State", NbtHelper.fromBlockState(sb.state()));
                if (sb.blockEntityNbt() != null) {
                    bTag.put("BE", sb.blockEntityNbt().copy());
                }
                blocksList.add(bTag);
            }
            ownerTag.put("Blocks", blocksList);
            ownersList.add(ownerTag);
        }
        nbt.put("Homes", ownersList);
        return nbt;
    }

    public static GoodnessHomeState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        GoodnessHomeState state = new GoodnessHomeState();
        var blockLookup = registryLookup.getWrapperOrThrow(RegistryKeys.BLOCK);
        NbtList ownersList = nbt.getList("Homes", 10);
        for (int i = 0; i < ownersList.size(); i++) {
            NbtCompound ownerTag = ownersList.getCompound(i);
            UUID owner = ownerTag.getUuid("Owner");
            NbtList blocksList = ownerTag.getList("Blocks", 10);
            List<SavedBlock> list = new ArrayList<>();
            for (int j = 0; j < blocksList.size(); j++) {
                NbtCompound bTag = blocksList.getCompound(j);
                int dx = bTag.getInt("dx");
                int dy = bTag.getInt("dy");
                int dz = bTag.getInt("dz");
                BlockState bState = NbtHelper.toBlockState(blockLookup, bTag.getCompound("State"));
                NbtCompound beNbt = bTag.contains("BE") ? bTag.getCompound("BE") : null;
                list.add(new SavedBlock(dx, dy, dz, bState, beNbt));
            }
            state.playerHomes.put(owner, list);
        }
        return state;
    }
}
