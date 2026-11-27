package com.domainexpansion.registry;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import com.domainexpansion.DomainExpansionMod;
import com.domainexpansion.domain.DomainType;
import com.domainexpansion.item.DomainOrbItem;

public class ModItems {
    public static final Item PERFECTION_ORB = registerOrb("perfection_orb", DomainType.PERFECTION);
    public static final Item CHIMERA_ORB = registerOrb("chimera_orb", DomainType.CHIMERA_SHADOW);
    public static final Item SENTENCING_ORB = registerOrb("deadly_sentencing_orb", DomainType.DEADLY_SENTENCING);
    public static final Item PROTECTION_ORB = registerOrb("protection_orb", DomainType.PROTECTION);
    public static final Item GOODNESS_ORB = registerOrb("players_goodness_orb", DomainType.PLAYERS_GOODNESS);

    public static final ItemGroup DOMAIN_TAB = Registry.register(
            Registries.ITEM_GROUP,
            Identifier.of(DomainExpansionMod.MOD_ID, "domain_tab"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.domain_expansion.domain_tab"))
                    .icon(() -> new ItemStack(PERFECTION_ORB))
                    .entries((context, entries) -> {
                        entries.add(PERFECTION_ORB);
                        entries.add(CHIMERA_ORB);
                        entries.add(SENTENCING_ORB);
                        entries.add(PROTECTION_ORB);
                        entries.add(GOODNESS_ORB);
                        entries.add(ModBlocks.DOMAIN_BARRIER);
                        entries.add(ModBlocks.DOMAIN_FLOOR);
                    })
                    .build()
    );

    private static Item registerOrb(String name, DomainType type) {
        return Registry.register(
                Registries.ITEM,
                Identifier.of(DomainExpansionMod.MOD_ID, name),
                new DomainOrbItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC), type)
        );
    }

    public static void register() {
        DomainExpansionMod.LOGGER.debug("Registered Domain Orbs");
    }
}
