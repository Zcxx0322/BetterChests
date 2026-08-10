package com.morechest.block;

import com.mojang.serialization.MapCodec;
import com.morechest.blockentity.StorageChestBlockEntity;
import com.morechest.screen.StorageChestScreenHandler;
import com.morechest.tier.ChestTier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * A storage chest block that extends vanilla {@link ChestBlock} to inherit:
 * - Double-chest merging (same-tier only, enforced by different block instances)
 * - Lid opening/closing animation
 * - Facing direction (North/South/East/West)
 * - Waterlogging support
 * - Player interaction and redstone behavior
 *
 * Overrides {@code getMenuProvider} to use our custom
 * {@link StorageChestScreenHandler} instead of the vanilla ChestMenu.
 */
public class StorageChestBlock extends ChestBlock {

    /**
     * Codec for serialization. Required in 1.21.1+.
     * Since our blocks are registered programmatically per-tier,
     * this codec is only used for data-driven features (structures, etc.).
     * Falls back to WOOD tier for deserialized instances.
     */
    public static final MapCodec<StorageChestBlock> CODEC =
        BlockBehaviour.simpleCodec(p ->
            new StorageChestBlock(ChestTier.WOOD,
                () -> com.morechest.blockentity.ModBlockEntities.STORAGE_CHEST));

    private final ChestTier tier;

    public StorageChestBlock(ChestTier tier, Supplier<BlockEntityType<? extends ChestBlockEntity>> blockEntityTypeSupplier) {
        super(
            BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.5F)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .isValidSpawn((a, b, c, d) -> false)
                .isRedstoneConductor((a, b, c) -> false)
                .isSuffocating((a, b, c) -> false)
                .isViewBlocking((a, b, c) -> false)
                .pushReaction(PushReaction.DESTROY),
            blockEntityTypeSupplier
        );
        this.tier = tier;
    }

    // ========== Codec (1.21.1+) ==========

    @Override
    public MapCodec<? extends ChestBlock> codec() {
        return CODEC;
    }

    // ========== Accessors ==========

    /** @return The chest tier for this block instance. */
    public ChestTier getTier() {
        return tier;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StorageChestBlockEntity(pos, state);
    }

    // ========== Menu Provider ==========

    /**
     * Creates {@link StorageChestScreenHandler} instead of ChestMenu.
     *
     * Uses the inherited {@link ChestBlock#combine} to merge two adjacent same-tier
     * chests into a single {@link CompoundContainer} — the GUI then shows the full
     * 2× capacity, exactly like a vanilla double chest. A lone chest gets its own
     * BlockEntity container.
     */
    private static final DoubleBlockCombiner.Combiner<ChestBlockEntity, Optional<MenuProvider>> MENU_PROVIDER_COMBINER =
        new DoubleBlockCombiner.Combiner<>() {
            @Override
            public Optional<MenuProvider> acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
                Container container = new CompoundContainer(first, second);
                ChestTier tier = tierOf(first);
                return Optional.of(new SimpleMenuProvider(
                    (containerId, playerInventory, player) ->
                        new StorageChestScreenHandler(containerId, playerInventory, container, tier),
                    first.getDisplayName()
                ));
            }

            @Override
            public Optional<MenuProvider> acceptSingle(ChestBlockEntity chest) {
                if (!(chest instanceof StorageChestBlockEntity be)) {
                    return Optional.empty();
                }
                return Optional.of(new SimpleMenuProvider(
                    (containerId, playerInventory, player) ->
                        new StorageChestScreenHandler(containerId, playerInventory, be, be.getTier()),
                    be.getDisplayName()
                ));
            }

            @Override
            public Optional<MenuProvider> acceptNone() {
                return Optional.empty();
            }
        };

    private static ChestTier tierOf(ChestBlockEntity be) {
        return be instanceof StorageChestBlockEntity storage ? storage.getTier() : ChestTier.WOOD;
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return this.combine(state, level, pos, false).apply(MENU_PROVIDER_COMBINER).orElse(null);
    }

    // ========== Interaction ==========

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        MenuProvider menuProvider = this.getMenuProvider(state, level, pos);
        if (menuProvider != null) {
            player.openMenu(menuProvider);
        }
        return InteractionResult.CONSUME;
    }
}
