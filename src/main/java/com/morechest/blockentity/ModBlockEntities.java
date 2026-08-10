package com.morechest.blockentity;

import com.morechest.MoreChest;
import com.morechest.block.ModBlocks;
import com.morechest.tier.ChestTier;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Registers the BlockEntityType for storage chests.
 * A single BE type handles all tiers — the tier is determined
 * from the block state at runtime.
 */
public final class ModBlockEntities {

    /** The single BlockEntityType for all chest tiers. */
    public static BlockEntityType<StorageChestBlockEntity> STORAGE_CHEST;

    /**
     * Called from {@link MoreChest#onInitialize()}.
     * Must be called AFTER {@code ModBlocks.register()}
     * so that all chest blocks exist for the builder.
     */
    public static void register() {
        Block[] allChestBlocks = ModBlocks.CHESTS.values().toArray(new Block[0]);

        STORAGE_CHEST = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            MoreChest.MOD_ID + ":storage_chest",
            FabricBlockEntityTypeBuilder.create(
                StorageChestBlockEntity::new,
                allChestBlocks
            ).build()
        );

        MoreChest.LOGGER.info("Registered storage_chest block entity type for {} tiers", allChestBlocks.length);
    }

    private ModBlockEntities() {}
}
