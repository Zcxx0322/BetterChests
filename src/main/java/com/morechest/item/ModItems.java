package com.morechest.item;

import com.morechest.MoreChest;
import com.morechest.block.ModBlocks;
import com.morechest.tier.ChestTier;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers all mod items and creative tab.
 */
public final class ModItems {

    /** Map of tier → registered BlockItem. */
    public static final Map<ChestTier, BlockItem> CHEST_ITEMS = new LinkedHashMap<>();

    /** The mod's creative tab. */
    public static CreativeModeTab CREATIVE_TAB;

    /**
     * Called from {@link MoreChest#onInitialize()}.
     * Must be called AFTER {@code ModBlocks.register()}.
     */
    public static void register() {
        // --- Register BlockItems ---
        for (ChestTier tier : ChestTier.values()) {
            Block block = ModBlocks.getBlock(tier);
            if (block == null) {
                MoreChest.LOGGER.error("Block not found for tier: {}", tier);
                continue;
            }

            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MoreChest.MOD_ID, tier.getBlockId());
            BlockItem item = (BlockItem) Registry.register(
                BuiltInRegistries.ITEM,
                id,
                new BlockItem(block, new Item.Properties())
            );

            CHEST_ITEMS.put(tier, item);
            MoreChest.LOGGER.debug("Registered item: {}", id);
        }

        // --- Creative Tab ---
        CREATIVE_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath(MoreChest.MOD_ID, "tab"),
            FabricItemGroup.builder()
                .icon(() -> new ItemStack(CHEST_ITEMS.get(ChestTier.DIAMOND)))
                .title(Component.translatable("itemGroup.morechest.tab"))
                .displayItems((displayContext, entries) -> {
                    for (ChestTier tier : ChestTier.values()) {
                        entries.accept(CHEST_ITEMS.get(tier));
                    }
                })
                .build()
        );

        // --- Also add to vanilla Functional Blocks tab ---
        ItemGroupEvents.modifyEntriesEvent(
            net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS
        ).register(entries -> {
            for (ChestTier tier : ChestTier.values()) {
                entries.addAfter(
                    net.minecraft.world.item.Items.CHEST,
                    new ItemStack(CHEST_ITEMS.get(tier))
                );
            }
        });

        MoreChest.LOGGER.info("Registered {} chest items and creative tab", CHEST_ITEMS.size());
    }

    public static BlockItem getItem(ChestTier tier) {
        return CHEST_ITEMS.get(tier);
    }

    private ModItems() {}
}
