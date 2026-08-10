package com.morechest;

import com.morechest.block.ModBlocks;
import com.morechest.blockentity.ModBlockEntities;
import com.morechest.config.ModConfig;
import com.morechest.item.ModItems;
import com.morechest.networking.ChestPagePayload;
import com.morechest.screen.ModScreenHandlers;
import com.morechest.screen.StorageChestScreenHandler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entry point for More Chest Plus mod.
 * Adds storage chests with various capacities, from Wood (27) to Netherite (256).
 */
public class MoreChest implements ModInitializer {

    public static final String MOD_ID = "morechest";
    public static final Logger LOGGER = LoggerFactory.getLogger("MoreChestPlus");

    @Override
    public void onInitialize() {
        LOGGER.info("More Chest Plus is initializing...");

        // Load config first — blocks/items may depend on config values
        ModConfig.load(FabricLoader.getInstance().getConfigDir());

        // Registration order matters:
        // 1. Blocks first
        ModBlocks.register();
        // 2. BlockEntities depend on blocks
        ModBlockEntities.register();
        // 3. Items depend on blocks
        ModItems.register();
        // 4. ScreenHandlers
        ModScreenHandlers.register();

        // 5. Networking — paged chest page changes
        PayloadTypeRegistry.playC2S().register(ChestPagePayload.TYPE, ChestPagePayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChestPagePayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof StorageChestScreenHandler handler
                        && handler.containerId == payload.containerId()) {
                    handler.setPage(payload.page());
                }
            });
        });

        LOGGER.info("More Chest Plus initialized successfully!");
    }
}
