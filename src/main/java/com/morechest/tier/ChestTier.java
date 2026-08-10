package com.morechest.tier;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Defines all chest tiers with their properties.
 * Each tier controls capacity, texture, GUI layout, and upgrade behavior.
 *
 * Capacity values:
 *   WOOD     = 27  (3 rows, vanilla chest size)
 *   COPPER   = 45  (5 rows)
 *   IRON     = 54  (6 rows, double vanilla chest size)
 *   GOLD     = 81  (9 rows)
 *   DIAMOND  = 108 (12 rows)
 *   EMERALD  = 144 (16 rows)
 *   NETHERITE = 256 (mix of shulker box + double chest)
 */
public enum ChestTier implements StringRepresentable {

    WOOD("wood", 27, 3, false, 0x8B6914),
    COPPER("copper", 45, 5, false, 0xD4794C),
    IRON("iron", 54, 6, true, 0xD1D1D1),
    GOLD("gold", 81, 9, true, 0xF5D040),
    DIAMOND("diamond", 108, 12, true, 0x33EBCB),
    EMERALD("emerald", 144, 16, true, 0x17DD62),
    NETHERITE("netherite", 256, 25, true, 0x4D494D);

    // ========== Fields ==========

    /** Lowercase name used for block/item IDs, texture paths, and serialization. */
    private final String name;

    /** Total inventory slots for a single chest of this tier. */
    private final int capacity;

    /**
     * Number of rows in the chest storage area (not including player inventory).
     * Calculated as ceil(capacity / 9). Player inventory adds 4 more rows.
     */
    private final int rows;

    /** Whether this tier can be used as an ingredient in upgrade recipes. */
    private final boolean upgradeable;

    /** RGB color as a packed int (0xRRGGBB), used for GUI tint and tooltip color. */
    private final int color;

    // ========== Constructor ==========

    ChestTier(String name, int capacity, int rows, boolean upgradeable, int color) {
        this.name = name;
        this.capacity = Math.max(9, ((capacity + 8) / 9) * 9); // Snap to multiple of 9
        this.rows = (this.capacity / 9);
        this.upgradeable = upgradeable;
        this.color = color;
    }

    // ========== Accessors ==========

    /** @return The serialized name (used by StringRepresentable). */
    @Override
    public @NotNull String getSerializedName() {
        return name;
    }

    /** @return Lowercase name identifier. */
    public String getName() {
        return name;
    }

    /** @return Total inventory slots for a single chest. Always a multiple of 9. */
    public int getCapacity() {
        return capacity;
    }

    /** @return Number of storage rows (9 slots each). */
    public int getRows() {
        return rows;
    }

    /** @return Total GUI rows = storage rows + 4 player inventory rows. */
    public int getTotalRows() {
        return rows + 4;
    }

    /** @return Whether this tier can be upgraded to a higher tier. */
    public boolean isUpgradeable() {
        return upgradeable;
    }

    /** @return Packed RGB color for GUI accents. */
    public int getColor() {
        return color;
    }

    /** @return Texture file name prefix, e.g. "iron" for "iron_chest.png". */
    public String getTextureName() {
        return name + "_chest";
    }

    /** @return Translation key for display name, e.g. "block.morechest.iron_chest". */
    public String getTranslationKey() {
        return "block.morechest." + name + "_chest";
    }

    /** @return Block ID path, e.g. "iron_chest". */
    public String getBlockId() {
        return name + "_chest";
    }

    // ========== Helpers ==========

    /**
     * Get the tier that comes after this one in the upgrade chain.
     * @return The next tier, or null if this is the highest.
     */
    public ChestTier next() {
        ChestTier[] values = values();
        int nextOrdinal = this.ordinal() + 1;
        return nextOrdinal < values.length ? values[nextOrdinal] : null;
    }

    @Override
    public String toString() {
        return name;
    }
}
