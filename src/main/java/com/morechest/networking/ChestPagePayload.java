package com.morechest.networking;

import com.morechest.MoreChest;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client → server request to change the visible page of a paged chest GUI.
 *
 * @param containerId The sync ID of the {@code StorageChestScreenHandler}.
 * @param page        The new page index.
 */
public record ChestPagePayload(int containerId, int page) implements CustomPacketPayload {

    public static final Type<ChestPagePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(MoreChest.MOD_ID, "chest_page"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChestPagePayload> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChestPagePayload::containerId,
            ByteBufCodecs.VAR_INT, ChestPagePayload::page,
            ChestPagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
