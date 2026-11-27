package com.domainexpansion.registry;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import com.domainexpansion.DomainExpansionMod;

public class ModBlocks {
    public static final Block DOMAIN_BARRIER = registerBlock(
            "domain_barrier",
            new Block(AbstractBlock.Settings.create().strength(-1.0f, 3600000.0f).luminance(state -> 2))
    );

    public static final Block DOMAIN_FLOOR = registerBlock(
            "domain_floor",
            new Block(AbstractBlock.Settings.create().strength(-1.0f, 3600000.0f).luminance(state -> 4))
    );

    private static Block registerBlock(String name, Block block) {
        Identifier id = Identifier.of(DomainExpansionMod.MOD_ID, name);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return Registry.register(Registries.BLOCK, id, block);
    }

    public static void register() {
        DomainExpansionMod.LOGGER.debug("Registered domain barrier blocks");
    }
}
