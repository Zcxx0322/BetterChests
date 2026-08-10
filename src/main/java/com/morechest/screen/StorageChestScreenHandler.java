package com.morechest.screen;

import com.morechest.tier.ChestTier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * ScreenHandler (Menu) for storage chests.
 *
 * Two modes:
 * - Small chests (≤ {@link #MAX_VANILLA_ROWS} rows, wood..gold) expose their full
 *   inventory with the vanilla GUI.
 * - Large chests (> 9 rows, diamond and up) use a paged GUI: a 6-row window into
 *   the chest plus next/previous page buttons. The server rebinds the window's
 *   slot indices to the current page and broadcasts the new window.
 *
 * Layout (top to bottom):
 *   [ Chest window / inventory ] → displayRows rows × 9 columns
 *   [ Player inventory ]        → 3 rows × 9 columns
 *   [ Hotbar ]                  → 1 row  × 9 columns
 */
public class StorageChestScreenHandler extends AbstractContainerMenu {

    // ========== Constants ==========
    private static final int SLOT_SIZE = 18;
    private static final int HOTBAR_COLS = 9;
    private static final int PLAYER_ROWS = 3;
    private static final int PLAYER_COLS = 9;
    private static final int PAGE_ROWS = 6;          // rows shown per page
    private static final int PAGE_SLOTS = PAGE_ROWS * 9;
    private static final int MAX_VANILLA_ROWS = 9;   // wood..gold use the vanilla GUI

    // ========== Fields ==========
    private final Container container;
    private final ChestTier tier;
    private final int chestRows;
    private final boolean paged;        // chestRows > MAX_VANILLA_ROWS
    private final int displayRows;      // paged ? PAGE_ROWS : chestRows
    private final SimpleContainerData pageData; // [0] = current page (synced)

    // ========== Constructors ==========

    /**
     * @param syncId          Container sync ID
     * @param playerInventory Player's inventory
     * @param container       The chest's item container (a BlockEntity, or a
     *                        {@code CompoundContainer} for a double chest)
     * @param tier            Chest tier
     */
    public StorageChestScreenHandler(int syncId, Inventory playerInventory, Container container, ChestTier tier) {
        this(syncId, playerInventory, container, tier, container.getContainerSize() / 9);
    }

    /**
     * @param syncId          Container sync ID
     * @param playerInventory Player's inventory
     * @param container       The chest's item container
     * @param tier            Chest tier
     * @param chestRows       Total chest rows in the container
     */
    public StorageChestScreenHandler(int syncId, Inventory playerInventory, Container container, ChestTier tier, int chestRows) {
        super(ModScreenHandlers.getScreenHandlerTypeForRows(chestRows), syncId);
        this.container = container;
        this.tier = tier;
        this.chestRows = chestRows;
        this.paged = chestRows > MAX_VANILLA_ROWS;
        this.displayRows = paged ? PAGE_ROWS : chestRows;
        this.pageData = new SimpleContainerData(1);

        // Start tracking the container
        container.startOpen(playerInventory.player);

        // --- Chest slots (a 6-row window for paged chests) ---
        int chestStartY = 18;
        for (int row = 0; row < displayRows; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9; // window position; the server offsets it when paging
                Slot slot = paged
                    ? new PagedChestSlot(container, index, 8 + col * SLOT_SIZE, chestStartY + row * SLOT_SIZE, chestRows * 9)
                    : new Slot(container, index, 8 + col * SLOT_SIZE, chestStartY + row * SLOT_SIZE);
                this.addSlot(slot);
            }
        }

        // --- Player inventory slots ---
        int playerInvStartY = chestStartY + displayRows * SLOT_SIZE + 13;
        for (int row = 0; row < PLAYER_ROWS; row++) {
            for (int col = 0; col < PLAYER_COLS; col++) {
                int index = col + row * PLAYER_COLS + HOTBAR_COLS;
                this.addSlot(new Slot(playerInventory, index, 8 + col * SLOT_SIZE, playerInvStartY + row * SLOT_SIZE));
            }
        }

        // --- Hotbar slots ---
        int hotbarY = playerInvStartY + PLAYER_ROWS * SLOT_SIZE + 4;
        for (int col = 0; col < HOTBAR_COLS; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * SLOT_SIZE, hotbarY));
        }

        this.addDataSlots(this.pageData);
    }

    // ========== Accessors ==========

    public ChestTier getTier() {
        return tier;
    }

    public int getChestRows() {
        return chestRows;
    }

    public boolean isPaged() {
        return paged;
    }

    public Container getContainer() {
        return container;
    }

    public int getPage() {
        return this.pageData.get(0);
    }

    public int getMaxPage() {
        return paged ? (int) Math.ceil(chestRows / (double) PAGE_ROWS) - 1 : 0;
    }

    /** @return Total height of the GUI in pixels (for screen rendering). */
    public int getGuiHeight() {
        return displayRows * SLOT_SIZE + 113;
    }

    // ========== Paging ==========

    /**
     * Server-side page change: clamp, record it, rebind the window slots to the new
     * page's rows, and broadcast the new window contents to the client.
     */
    public void setPage(int page) {
        int clamped = Math.max(0, Math.min(getMaxPage(), page));
        if (this.pageData.get(0) == clamped) {
            return;
        }
        this.pageData.set(0, clamped);
        if (paged) {
            for (int i = 0; i < PAGE_SLOTS; i++) {
                this.getSlot(i).index = clamped * PAGE_SLOTS + i;
            }
            this.broadcastChanges();
        }
    }

    /** Client-side page change (immediate local feedback; the server applies it). */
    public void setPageLocal(int page) {
        this.pageData.set(0, Math.max(0, Math.min(getMaxPage(), page)));
    }

    // ========== Interaction ==========

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }

    // ========== Shift-Click (Quick Move) ==========

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);

        if (slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            result = stackInSlot.copy();

            int chestEnd = displayRows * 9;
            int playerStart = chestEnd;
            int playerEnd = playerStart + 36; // 27 + 9 hotbar

            if (slotIndex < chestEnd) {
                // Moving FROM chest TO player inventory
                if (!this.moveItemStackTo(stackInSlot, chestEnd, playerEnd, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Moving FROM player inventory TO chest window
                if (!this.moveItemStackTo(stackInSlot, 0, chestEnd, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stackInSlot.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, stackInSlot);
        }

        return result;
    }

    /**
     * A chest window slot that treats out-of-range indices (the tail of the last
     * page, when the chest row count isn't a multiple of the page size) as empty.
     */
    private static final class PagedChestSlot extends Slot {
        private final int totalSize;

        PagedChestSlot(Container container, int index, int x, int y, int totalSize) {
            super(container, index, x, y);
            this.totalSize = totalSize;
        }

        @Override
        public ItemStack getItem() {
            if (this.index >= totalSize) {
                return ItemStack.EMPTY;
            }
            return super.getItem();
        }

        @Override
        public void set(ItemStack stack) {
            if (this.index >= totalSize) {
                return;
            }
            super.set(stack);
        }

        @Override
        public void setByPlayer(ItemStack stack) {
            if (this.index >= totalSize) {
                return;
            }
            super.setByPlayer(stack);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.index < totalSize && super.mayPlace(stack);
        }
    }
}
