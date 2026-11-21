package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SaveRecipeTreeMessage(CompoundTag root) implements ModPacket {
    public static final CustomPacketPayload.Type<SaveRecipeTreeMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("save_recipe_tree"));
    public static final StreamCodec<FriendlyByteBuf, SaveRecipeTreeMessage> STREAM_CODEC = ModPacket.codec(SaveRecipeTreeMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeNbt(this.root);
    }

    public static SaveRecipeTreeMessage decode(FriendlyByteBuf buf) {
        return new SaveRecipeTreeMessage(buf.readNbt());
    }

    public static void handle(SaveRecipeTreeMessage packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null && player.getMainHandItem().is(ModItems.COOKING_GUIDE.get())) {
                CookingGuideItem.setRecipeRoot(player.getMainHandItem(), packet.root);
            }
        });
    }
}
