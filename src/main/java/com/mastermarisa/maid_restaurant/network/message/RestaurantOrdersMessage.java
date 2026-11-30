package com.mastermarisa.maid_restaurant.network.message;

import com.mastermarisa.maid_restaurant.client.gui.screen.RestaurantManualScreen;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.request.RequestPool;
import com.mastermarisa.maid_restaurant.core.request.ServingRequest;
import com.mastermarisa.maid_restaurant.core.request.ServingRequestBus;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantKey;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantOrderInfo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record RestaurantOrdersMessage(RestaurantKey restaurant, int requestId, List<RestaurantOrderInfo> cooking,
                                      List<RestaurantOrderInfo> serving) {
    public static void encode(RestaurantOrdersMessage message, FriendlyByteBuf buf) {
        buf.writeUUID(message.restaurant.uuid());
        buf.writeUtf(message.restaurant.name());
        buf.writeVarInt(message.requestId);
        buf.writeCollection(message.cooking, RestaurantOrderInfo::encode);
        buf.writeCollection(message.serving, RestaurantOrderInfo::encode);
    }

    public static RestaurantOrdersMessage decode(FriendlyByteBuf buf) {
        RestaurantKey restaurant = new RestaurantKey(buf.readUUID(), buf.readUtf());
        int requestId = buf.readVarInt();
        List<RestaurantOrderInfo> cooking = buf.readList(RestaurantOrderInfo::decode);
        List<RestaurantOrderInfo> serving = buf.readList(RestaurantOrderInfo::decode);
        return new RestaurantOrdersMessage(restaurant, requestId, cooking, serving);
    }

    public static void handle(RestaurantOrdersMessage message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> RestaurantManualScreen.accept(message)));
        context.get().setPacketHandled(true);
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
