package com.morechest.screen;

import com.morechest.MoreChest;
import com.morechest.blockentity.StorageChestBlockEntity;
import com.morechest.tier.ChestTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders a storage chest with its tier-specific texture.
 *
 * This is a faithful copy of the vanilla {@link net.minecraft.client.renderer.blockentity.ChestRenderer}
 * with the material swapped for the tier texture. This keeps all of vanilla's behavior:
 * - Correct double-chest composition (each half uses its own {@code _left}/{@code _right}
 *   half-texture, so the two 15-wide half models do not clip)
 * - Combined lid-openness across both halves of a double chest (via the block's
 *   {@link DoubleBlockCombiner})
 * - Lid open/close animation
 */
public class StorageChestRenderer implements BlockEntityRenderer<StorageChestBlockEntity> {

    /** Cached materials per texture name (e.g. "diamond_chest", "diamond_chest_left"). */
    private static final Map<String, Material> MATERIALS = new HashMap<>();

    private final ModelPart lid;
    private final ModelPart bottom;
    private final ModelPart lock;
    private final ModelPart doubleLeftLid;
    private final ModelPart doubleLeftBottom;
    private final ModelPart doubleLeftLock;
    private final ModelPart doubleRightLid;
    private final ModelPart doubleRightBottom;
    private final ModelPart doubleRightLock;

    public StorageChestRenderer(BlockEntityRendererProvider.Context context) {
        ModelPart single = context.bakeLayer(ModelLayers.CHEST);
        this.lid = single.getChild("lid");
        this.bottom = single.getChild("bottom");
        this.lock = single.getChild("lock");

        ModelPart left = context.bakeLayer(ModelLayers.DOUBLE_CHEST_LEFT);
        this.doubleLeftLid = left.getChild("lid");
        this.doubleLeftBottom = left.getChild("bottom");
        this.doubleLeftLock = left.getChild("lock");

        ModelPart right = context.bakeLayer(ModelLayers.DOUBLE_CHEST_RIGHT);
        this.doubleRightLid = right.getChild("lid");
        this.doubleRightBottom = right.getChild("bottom");
        this.doubleRightLock = right.getChild("lock");
    }

    /** Tier material for the given chest type (SINGLE / LEFT / RIGHT half-texture). */
    private static Material getMaterial(ChestTier tier, ChestType chestType) {
        String name = tier.getTextureName() + switch (chestType) {
            case SINGLE -> "";
            case LEFT -> "_left";
            case RIGHT -> "_right";
        };
        return MATERIALS.computeIfAbsent(name, n ->
            new Material(Sheets.CHEST_SHEET,
                ResourceLocation.fromNamespaceAndPath(MoreChest.MOD_ID, "entity/chest/" + n)));
    }

    @Override
    public void render(StorageChestBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {

        Level level = blockEntity.getLevel();
        boolean hasLevel = level != null;

        BlockState state = hasLevel
            ? blockEntity.getBlockState()
            : Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH);

        ChestType chestType = state.hasProperty(ChestBlock.TYPE)
            ? state.getValue(ChestBlock.TYPE)
            : ChestType.SINGLE;

        Block block = state.getBlock();
        if (!(block instanceof ChestBlock chestBlock)) {
            return;
        }

        poseStack.pushPose();

        // --- World transform (mirrors vanilla ChestRenderer) ---
        float rotation = state.getValue(ChestBlock.FACING).toYRot();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-rotation));
        poseStack.translate(-0.5F, -0.5F, -0.5F);

        // --- Lid openness, combined across both halves of a double chest ---
        float openness;
        int light = packedLight;
        if (hasLevel) {
            DoubleBlockCombiner.NeighborCombineResult<? extends ChestBlockEntity> combined =
                chestBlock.combine(state, level, blockEntity.getBlockPos(), true);
            openness = combined.apply(ChestBlock.opennessCombiner(blockEntity)).get(partialTick);
            light = combined.apply(new BrightnessCombiner<>()).applyAsInt(packedLight);
        } else {
            openness = blockEntity.getOpenNess(partialTick);
        }
        openness = 1.0F - openness;
        openness = 1.0F - openness * openness * openness;

        // --- Tier texture (left/right halves use their half-texture) ---
        Material material = getMaterial(blockEntity.getTier(), chestType);
        VertexConsumer vertexConsumer = material.buffer(buffer, RenderType::entityCutout);

        switch (chestType) {
            case SINGLE -> render(poseStack, vertexConsumer,
                lid, lock, bottom, openness, light, packedOverlay);
            case LEFT -> render(poseStack, vertexConsumer,
                doubleLeftLid, doubleLeftLock, doubleLeftBottom, openness, light, packedOverlay);
            case RIGHT -> render(poseStack, vertexConsumer,
                doubleRightLid, doubleRightLock, doubleRightBottom, openness, light, packedOverlay);
        }

        poseStack.popPose();
    }

    private void render(PoseStack poseStack, VertexConsumer buffer,
                        ModelPart lidPart, ModelPart lockPart, ModelPart bottomPart,
                        float openness, int packedLight, int packedOverlay) {
        lidPart.xRot = -(openness * 1.5707964F);
        lockPart.xRot = lidPart.xRot;
        lidPart.render(poseStack, buffer, packedLight, packedOverlay);
        lockPart.render(poseStack, buffer, packedLight, packedOverlay);
        bottomPart.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
