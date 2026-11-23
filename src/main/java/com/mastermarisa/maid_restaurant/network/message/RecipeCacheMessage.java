package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.event.ClientRecipeCache;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RecipeCacheMessage(byte[] data) implements ModPacket {
    public static final CustomPacketPayload.Type<RecipeCacheMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("recipe_cache"));
    public static final StreamCodec<FriendlyByteBuf, RecipeCacheMessage> STREAM_CODEC = ModPacket.codec(RecipeCacheMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByteArray(this.data);
    }

    public static RecipeCacheMessage decode(FriendlyByteBuf buf) {
        return new RecipeCacheMessage(buf.readByteArray());
    }

    public static void handle(RecipeCacheMessage message, IPayloadContext context) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            context.enqueueWork(() -> ClientRecipeCache.apply(message.data));
        }
    }
}
