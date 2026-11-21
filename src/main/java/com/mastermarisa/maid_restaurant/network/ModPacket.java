package com.mastermarisa.maid_restaurant.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.function.Function;

/**
 * Base type for every mod packet.
 * <p>
 * 1.20.1 used Forge's {@code SimpleChannel} with hand written {@code encode}/{@code decode}/{@code handle} trios. 1.21.1
 * uses {@link CustomPacketPayload}; keeping the same trio keeps the ported message classes close to the originals:
 * {@link #encode(FriendlyByteBuf)} is the old {@code encode(message, buf)} body and each message still exposes a static
 * {@code decode(buf)} that {@link #codec(Function)} wraps into a {@link StreamCodec}.
 */
public interface ModPacket extends CustomPacketPayload {
    /**
     * Writes the payload body. The payload id is written by the framework, do not write it here.
     */
    void encode(FriendlyByteBuf buf);

    /**
     * Adapts an old style {@code decode(buf)} method to a {@link StreamCodec}.
     */
    static <T extends ModPacket> StreamCodec<FriendlyByteBuf, T> codec(Function<FriendlyByteBuf, T> decoder) {
        return new StreamCodec<>() {
            @Override
            public T decode(FriendlyByteBuf buf) {
                return decoder.apply(buf);
            }

            @Override
            public void encode(FriendlyByteBuf buf, T value) {
                value.encode(buf);
            }
        };
    }

    /**
     * Convenience helper: the packet handlers run on the main thread by default, so most handlers can just work on the
     * player directly. Messages that touch server state use this to be explicit about the hand-off.
     */
    static void execute(IPayloadContext context, Runnable action) {
        context.enqueueWork(action);
    }
}
