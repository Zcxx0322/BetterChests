package com.morechest.block;

import com.morechest.MoreChest;
import com.morechest.tier.ChestTier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registers all chest blocks.
 * One block instance per {@link ChestTier}.
 *
 * Sibling blocks of the same tier cannot merge — only same-tier
 * blocks placed adjacent to each other form a double chest.
 */
public final class ModBlocks {

    /** Ordered map of tier → registered block. */
    public static final Map<ChestTier, Block> CHESTS = new LinkedHashMap<>();

    /**
     * Called from {@link MoreChest#onInitialize()}.
     * Must be called BEFORE {@code ModBlockEntities.register()}
     * because the BE type builder references these blocks.
     */
    public static void register() {
        for (ChestTier tier : ChestTier.values()) {
            // Create the block with a lazy supplier for the BE type.
            // The BE type will be registered later; this supplier
            // resolves correctly at runtime when a chest is placed.
            StorageChestBlock block = new StorageChestBlock(
                tier,
                () -> com.morechest.blockentity.ModBlockEntities.STORAGE_CHEST
            );

            Registry.register(
                BuiltInRegistries.BLOCK,
                MoreChest.MOD_ID + ":" + tier.getBlockId(),
                block
            );

            CHESTS.put(tier, block);
            MoreChest.LOGGER.debug("Registered block: {}", tier.getBlockId());
        }
    }

    /** Get the block for a given tier. */
    public static Block getBlock(ChestTier tier) {
        return CHESTS.get(tier);
    }

    private ModBlocks() {}
}
