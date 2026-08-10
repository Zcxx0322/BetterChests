package com.morechest.blockentity;

import com.morechest.MoreChest;
import com.morechest.block.StorageChestBlock;
import com.morechest.screen.StorageChestScreenHandler;
import com.morechest.tier.ChestTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity for storage chests with dynamic capacity.
 *
 * Extends {@link ChestBlockEntity} to inherit:
 * - ContainerOpenersCounter (tracks viewing players)
 * - ChestLidController (lid animation)
 * - Loot table support (via RandomizableContainerBlockEntity)
 *
 * Overrides {@code getItems()} / {@code setItems()} to provide
 * a tier-sized inventory instead of the hardcoded 27 slots.
 */
public class StorageChestBlockEntity extends ChestBlockEntity {

    private static final String TAG_CUSTOM_NAME = "CustomName";

    /** Dynamically-sized inventory. */
    private NonNullList<ItemStack> inventory;

    /** Resolved from block state. */
    private ChestTier tier;

    @Nullable
    private Component customName;

    /**
     * Openers counter identical to vanilla's, except {@code isOwnContainer}
     * recognizes our {@link StorageChestScreenHandler} (vanilla only checks
     * {@code ChestMenu}, which would make the periodic recheck think nobody is
     * viewing the chest and slam the lid shut while the GUI is open).
     */
    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            StorageChestBlockEntity.playOpenSound(level, pos, state, SoundEvents.CHEST_OPEN);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            StorageChestBlockEntity.playOpenSound(level, pos, state, SoundEvents.CHEST_CLOSE);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int count, int oldCount) {
            StorageChestBlockEntity.this.signalOpenCount(level, pos, state, count, oldCount);
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            if (!(player.containerMenu instanceof StorageChestScreenHandler menu)) {
                return false;
            }
            Container container = menu.getContainer();
            return container == StorageChestBlockEntity.this
                || container instanceof CompoundContainer
                    && ((CompoundContainer) container).contains(StorageChestBlockEntity.this);
        }
    };

    // ========== Constructor ==========

    public StorageChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_CHEST, pos, state);
        this.tier = resolveTier(state);
        this.inventory = NonNullList.withSize(this.tier.getCapacity(), ItemStack.EMPTY);
    }

    // ========== Tier ==========

    private ChestTier resolveTier(BlockState state) {
        if (state.getBlock() instanceof StorageChestBlock chestBlock) {
            return chestBlock.getTier();
        }
        MoreChest.LOGGER.warn("Block at {} is not a StorageChestBlock", this.getBlockPos());
        return ChestTier.WOOD;
    }

    public ChestTier getTier() {
        return tier;
    }

    // ========== Inventory — override vanilla's fixed 27-slot list ==========

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.inventory;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> list) {
        this.inventory = list;
    }

    @Override
    public int getContainerSize() {
        return this.inventory.size();
    }

    // ========== Display ==========

    @Override
    protected Component getDefaultName() {
        if (this.customName != null) {
            return this.customName;
        }
        return Component.translatable(tier.getTranslationKey());
    }

    public void setCustomName(@Nullable Component name) {
        this.customName = name;
    }

    // ========== Open / Close (lid tracking) ==========

    @Override
    public void startOpen(Player player) {
        if (!this.remove && !player.isSpectator()) {
            this.openersCounter.incrementOpeners(player, this.getLevel(), this.getBlockPos(), this.getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!this.remove && !player.isSpectator()) {
            this.openersCounter.decrementOpeners(player, this.getLevel(), this.getBlockPos(), this.getBlockState());
        }
    }

    @Override
    public void recheckOpen() {
        this.openersCounter.recheckOpeners(this.getLevel(), this.getBlockPos(), this.getBlockState());
    }

    /**
     * Play the open/close sound, replicating {@code ChestBlockEntity.playSound}
     * (which is package-private). The LEFT half of a double chest stays silent;
     * the RIGHT half plays the sound shifted toward its partner.
     */
    private static void playOpenSound(Level level, BlockPos pos, BlockState state, net.minecraft.sounds.SoundEvent sound) {
        ChestType type = state.getValue(ChestBlock.TYPE);
        if (type == ChestType.LEFT) {
            return;
        }
        double x = (double) pos.getX() + 0.5;
        double y = (double) pos.getY() + 0.5;
        double z = (double) pos.getZ() + 0.5;
        if (type == ChestType.RIGHT) {
            Direction connected = ChestBlock.getConnectedDirection(state);
            x += connected.getStepX() * 0.5;
            z += connected.getStepZ() * 0.5;
        }
        level.playSound(null, x, y, z, sound, SoundSource.BLOCKS,
            0.5F, level.random.nextFloat() * 0.1F + 0.9F);
    }

    // ========== Menu ==========

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory) {
        return new StorageChestScreenHandler(containerId, playerInventory, this, this.tier);
    }

    // ========== NBT ==========

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!this.trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, this.inventory, registries);
        }
        if (this.customName != null) {
            tag.putString(TAG_CUSTOM_NAME, Component.Serializer.toJson(this.customName, registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Re-resolve tier and recreate inventory with correct size
        this.tier = resolveTier(this.getBlockState());
        this.inventory = NonNullList.withSize(this.tier.getCapacity(), ItemStack.EMPTY);
        if (!this.tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, this.inventory, registries);
        }
        if (tag.contains(TAG_CUSTOM_NAME, 8)) {
            this.customName = Component.Serializer.fromJson(tag.getString(TAG_CUSTOM_NAME), registries);
        }
    }
}
