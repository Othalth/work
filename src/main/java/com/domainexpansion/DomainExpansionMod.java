package com.domainexpansion;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.domainexpansion.domain.DomainManager;
import com.domainexpansion.registry.ModBlocks;
import com.domainexpansion.registry.ModEntities;
import com.domainexpansion.registry.ModItems;
import com.domainexpansion.registry.ModSounds;

public class DomainExpansionMod implements ModInitializer {
    public static final String MOD_ID = "domain_expansion";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModSounds.register();
        ModBlocks.register();
        ModItems.register();
        ModEntities.register();

        ServerTickEvents.END_WORLD_TICK.register(DomainManager::tickWorld);
        ServerLifecycleEvents.SERVER_STOPPING.register(DomainManager::restoreAllOnShutdown);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("domainplea")
                    .then(CommandManager.argument("choice", StringArgumentType.word())
                            .executes(ctx -> {
                                ServerPlayerEntity player = ctx.getSource().getPlayer();
                                if (player != null) {
                                    String choice = StringArgumentType.getString(ctx, "choice");
                                    DomainManager.handleDefendantPlea(player, choice);
                                }
                                return 1;
                            })));

            dispatcher.register(CommandManager.literal("domainpredict")
                    .then(CommandManager.argument("choice", StringArgumentType.word())
                            .executes(ctx -> {
                                ServerPlayerEntity player = ctx.getSource().getPlayer();
                                if (player != null) {
                                    String choice = StringArgumentType.getString(ctx, "choice");
                                    DomainManager.handleJudgePrediction(player, choice);
                                }
                                return 1;
                            })));
        });

        LOGGER.info("Loaded {} ({})", "Domain Expansion Specialty", MOD_ID);
    }
}
