package com.morechest;

import com.morechest.block.ModBlocks;
import com.morechest.blockentity.ModBlockEntities;
import com.morechest.blockentity.StorageChestBlockEntity;
import com.morechest.item.ModItems;
import com.morechest.screen.ModScreenHandlers;
import com.morechest.screen.StorageChestRenderer;
import com.morechest.screen.StorageChestScreen;
import com.morechest.tier.ChestTier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Client-side entry point for More Chest Plus.
 * Registers:
 * - Screen renderers for each chest GUI row count
 * - ChestRenderer for 3D chest model (lid animation, double chest)
 * - Built-in item renderers so chest items show as real 3D chests
 *   (like vanilla chests) with the tier texture.
 */
public class MoreChestClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Register GUI screens for each row count (single + double chest sizes)
        for (int rows : ModScreenHandlers.getRowCounts()) {
            MenuScreens.register(
                ModScreenHandlers.getScreenHandlerTypeForRows(rows),
                StorageChestScreen::new
            );
        }

        // Register the tier-colored ChestRenderer for our chest blocks.
        BlockEntityRenderers.register(
            ModBlockEntities.STORAGE_CHEST,
            StorageChestRenderer::new
        );

        // Chest items render as real 3D chests with the tier texture.
        // The item model is minecraft:builtin/entity, so this renderer is used
        // in the inventory, hand, item frame, etc.
        for (ChestTier tier : ChestTier.values()) {
            Item item = ModItems.getItem(tier);
            BuiltinItemRendererRegistry.INSTANCE.register(item, (stack, transformType, poseStack, buffer, light, overlay) -> {
                BlockState state = ModBlocks.getBlock(tier).defaultBlockState();
                StorageChestBlockEntity dummy = new StorageChestBlockEntity(BlockPos.ZERO, state);
                Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(dummy, poseStack, buffer, light, overlay);
            });
        }

        MoreChest.LOGGER.info("More Chest Plus client initialized! " +
            "Registered {} screen types, chest renderer, and {} item renderers.",
            ModScreenHandlers.getRowCounts().size(), ChestTier.values().length);
    }
}
