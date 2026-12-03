package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.client.gui.screen.RestaurantManualScreen;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.RequestPool;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantOrderInfo;
import com.mastermarisa.maid_restaurant.network.ModPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record RestaurantOrdersMessage(RestaurantKey restaurant, int requestId, List<RestaurantOrderInfo> cooking,
                                      List<RestaurantOrderInfo> serving) implements ModPacket {
    public static final CustomPacketPayload.Type<RestaurantOrdersMessage> TYPE =
            new CustomPacketPayload.Type<>(MaidRestaurant.modLoc("restaurant_orders"));
    public static final StreamCodec<FriendlyByteBuf, RestaurantOrdersMessage> STREAM_CODEC = ModPacket.codec(RestaurantOrdersMessage::decode);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.restaurant.uuid());
        buf.writeUtf(this.restaurant.name());
        buf.writeVarInt(this.requestId);
        buf.writeCollection(this.cooking, RestaurantOrderInfo::encode);
        buf.writeCollection(this.serving, RestaurantOrderInfo::encode);
    }

    public static RestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        RestaurantKey restaurant = new RestaurantKey(buf.readUUID(), buf.readUtf());
        int requestId = buf.readVarInt();
        List<RestaurantOrderInfo> cooking = buf.readList(RestaurantOrderInfo::decode);
        List<RestaurantOrderInfo> serving = buf.readList(RestaurantOrderInfo::decode);
        return new RestaurantOrdersMessage(restaurant, requestId, cooking, serving);
    }

    public static void handle(RestaurantOrdersMessage message, IPayloadContext context) {
        context.enqueueWork(() -> RestaurantManualScreen.accept(message));
    }

    public static RestaurantOrdersMessage of(ServerLevel level, RestaurantKey restaurant, int requestId) {
        List<RestaurantOrderInfo> cooking = new ArrayList<>();
        RequestPool<CookingRequest> cookingPool = CookingRequestBus.getInstance(level).pool(restaurant.uuid());
        if (cookingPool != null) {
            for (var entry : cookingPool.getEntries()) {
                CookingRequest request = entry.getRequest();
                cooking.add(new RestaurantOrderInfo(entry.getId(), request.root.getIngredient(),
                        request.root.getCount(), entry.getOwner() != null, 0));
            }
        }

        List<RestaurantOrderInfo> serving = new ArrayList<>();
        RequestPool<ServingRequest> servingPool = ServingRequestBus.getInstance(level).pool(restaurant.uuid());
        if (servingPool != null) {
            for (var entry : servingPool.getEntries()) {
                ServingRequest request = entry.getRequest();
                serving.add(new RestaurantOrderInfo(entry.getId(), request.dish,
                        request.count, entry.getOwner() != null, request.targets.size()));
            }
        }

        return new RestaurantOrdersMessage(restaurant, requestId, cooking, serving);
    }
}
