package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.client.event.ClientRecipeCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RecipeCacheMessage(byte[] data) {
    public static void encode(RecipeCacheMessage message, FriendlyByteBuf buf) {
        buf.writeByteArray(message.data);
    }

    public static RecipeCacheMessage decode(FriendlyByteBuf buf) {
        return new RecipeCacheMessage(buf.readByteArray());
    }

    public static void handle(RecipeCacheMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientRecipeCache.apply(message.data)));
        context.get().setPacketHandled(true);
    }
}
