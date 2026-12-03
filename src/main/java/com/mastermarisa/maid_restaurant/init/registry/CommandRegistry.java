package com.mastermarisa.maid_restaurant.init.registry;

import com.mastermarisa.maid_restaurant.MaidRestaurant;
import com.mastermarisa.maid_restaurant.core.request.CookingRequest;
import com.mastermarisa.maid_restaurant.core.request.CookingRequestBus;
import com.mastermarisa.maid_restaurant.core.tree.RecipeNode;
import com.mastermarisa.maid_restaurant.core.world.LevelRecipeLookup;
import com.mastermarisa.maid_restaurant.data.restaurant.RestaurantRegistry;
import com.mastermarisa.maid_restaurant.init.ModItems;
import com.mastermarisa.maid_restaurant.item.CookingGuideItem;
import com.mastermarisa.maid_restaurant.utils.ItemData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;

@EventBusSubscriber(modid = MaidRestaurant.MOD_ID)
public class CommandRegistry {
    private static final SuggestionProvider<CommandSourceStack> RESTAURANT_NAMES = (context, builder) -> {
        Player player = context.getSource().getPlayer();
        if (player != null) {
            for (RestaurantRegistry.Entry entry : RestaurantRegistry.get(context.getSource().getServer()).list(player.getUUID())) {
                builder.suggest(entry.name());
            }
        }
        return builder.buildFuture();
    };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("restaurant")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("list")
                        .executes(context -> {
                            Player player = context.getSource().getPlayer();
                            if (player == null) {
                                context.getSource().sendFailure(Component.translatable("command.maid_restaurant.player_only").withStyle(ChatFormatting.RED));
                                return 1;
                            }
                            var entries = RestaurantRegistry.get(context.getSource().getServer()).list(player.getUUID());
                            if (entries.isEmpty()) {
                                context.getSource().sendSuccess(() -> Component.translatable("command.maid_restaurant.no_restaurant"), false);
                                return 1;
                            }
                            context.getSource().sendSuccess(() -> Component.translatable("command.maid_restaurant.restaurant_list", entries.size()), false);
                            for (var entry : entries) {
                                context.getSource().sendSuccess(() -> Component.literal("%s  %s".formatted(entry.uuid(), entry.name()))
                                        .withStyle(ChatFormatting.GRAY), false);
                            }
                            return 1;
                        }))
                .then(Commands.literal("cooking_request")
                        .then(Commands.literal("send")
                                .then(Commands.argument("restaurant_name", StringArgumentType.string())
                                        .suggests(RESTAURANT_NAMES)
                                        .executes(context -> {
                                            Player player = context.getSource().getPlayer();
                                            if (player == null) {
                                                context.getSource().sendFailure(Component.translatable("command.maid_restaurant.player_only").withStyle(ChatFormatting.RED));
                                                return 1;
                                            }
                                            ServerLevel level = context.getSource().getLevel();
                                            String name = StringArgumentType.getString(context, "restaurant_name");
                                            sendRequest(level, player, name, 1, context);
                                            return 1;
                                        })
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                                .executes(context -> {
                                                    Player player = context.getSource().getPlayer();
                                                    if (player == null) {
                                                        context.getSource().sendFailure(Component.translatable("command.maid_restaurant.player_only").withStyle(ChatFormatting.RED));
                                                        return 1;
                                                    }
                                                    ServerLevel level = context.getSource().getLevel();
                                                    String name = StringArgumentType.getString(context, "restaurant_name");
                                                    int count = IntegerArgumentType.getInteger(context, "count");
                                                    sendRequest(level, player, name, count, context);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("clear")
                                .then(Commands.argument("restaurant_name", StringArgumentType.string())
                                        .suggests(RESTAURANT_NAMES)
                                        .executes(context -> {
                                            Player player = context.getSource().getPlayer();
                                            if (player == null) {
                                                context.getSource().sendFailure(Component.translatable("command.maid_restaurant.player_only").withStyle(ChatFormatting.RED));
                                                return 1;
                                            }
                                            ServerLevel level = context.getSource().getLevel();
                                            String name = StringArgumentType.getString(context, "restaurant_name");
                                            RestaurantRegistry.Entry entry = RestaurantRegistry.get(level.getServer())
                                                    .findByName(player.getUUID(), name.trim());
                                            if (entry == null) {
                                                context.getSource().sendFailure(Component.translatable("command.maid_restaurant.restaurant_not_found", name).withStyle(ChatFormatting.RED));
                                                return 1;
                                            }
                                            CookingRequestBus.getInstance(level).clear(entry.uuid());
                                            return 1;
                                        }))))
                );
    }

    private static void sendRequest(ServerLevel level, Player player, String name, int count, CommandContext<CommandSourceStack> context) {
        ItemStack itemInHand = player.getMainHandItem();
        if (!itemInHand.is(ModItems.COOKING_GUIDE.get()) || !ItemData.has(itemInHand)) {
            context.getSource().sendFailure(Component.translatable("command.maid_restaurant.invalid_guide").withStyle(ChatFormatting.RED));
            return;
        }
        RestaurantRegistry.Result result = RestaurantRegistry.get(level.getServer())
                .findOrCreate(player.getUUID(), name);
        if (!result.isSuccess()) {
            context.getSource().sendFailure(RestaurantRegistry.failMessage(result.fail()));
            return;
        }

        CookingRequest request = new CookingRequest(RecipeNode.fromNBT(CookingGuideItem.getRecipeRoot(itemInHand)));
        request.root.applyCount(LevelRecipeLookup.of(level), count);
        CookingRequestBus.getInstance(level).enqueue(result.entry().uuid(), request, level.getGameTime());
        context.getSource().sendSuccess(() -> Component.translatable("command.maid_restaurant.request_sent").withStyle(ChatFormatting.GREEN), true);
    }
}
