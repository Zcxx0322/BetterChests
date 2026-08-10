package com.morechest.screen;

import com.morechest.MoreChest;
import com.morechest.tier.ChestTier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Registers ScreenHandler (Menu) types, keyed by GUI row count.
 *
 * A chest tier can be opened as a single chest (capacity / 9 rows) or as a double
 * chest (2 × capacity / 9 rows). The client reconstructs the menu from the
 * {@link MenuType} alone, so the slot count must be derivable from it — that is why
 * types are registered per row count instead of per tier: the client factory builds
 * a matching dummy container of {@code rows * 9} slots.
 */
public final class ModScreenHandlers {

    private static final Map<Integer, MenuType<StorageChestScreenHandler>> HANDLERS = new LinkedHashMap<>();

    /**
     * Called from {@link MoreChest#onInitialize()}.
     */
    public static void register() {
        for (int rows : getRowCounts()) {
            int slots = rows * 9;
            MenuType<StorageChestScreenHandler> type = new MenuType<>(
                (syncId, playerInventory) ->
                    new StorageChestScreenHandler(syncId, playerInventory,
                        new SimpleContainer(slots), ChestTier.WOOD, rows),
                FeatureFlags.VANILLA_SET
            );

            Registry.register(
                BuiltInRegistries.MENU,
                MoreChest.MOD_ID + ":rows_" + rows,
                type
            );

            HANDLERS.put(rows, type);
            MoreChest.LOGGER.debug("Registered screen handler for {} rows", rows);
        }
    }

    /**
     * Every row count a storage chest GUI can have:
     * each tier's single-chest rows plus its double-chest rows (2×).
     */
    public static Set<Integer> getRowCounts() {
        Set<Integer> rows = new TreeSet<>();
        for (ChestTier tier : ChestTier.values()) {
            rows.add(tier.getRows());
            rows.add(tier.getRows() * 2);
        }
        return rows;
    }

    /** Get the MenuType for a specific GUI row count. */
    public static MenuType<StorageChestScreenHandler> getScreenHandlerTypeForRows(int rows) {
        MenuType<StorageChestScreenHandler> type = HANDLERS.get(rows);
        if (type == null) {
            throw new IllegalStateException("No screen handler registered for " + rows + " rows");
        }
        return type;
    }

    private ModScreenHandlers() {}
}
