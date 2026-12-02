package com.mastermarisa.maid_restaurant.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class ClientUtil {
    @Nullable
    public static BlockPos selectedBlock() {
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (hitResult != null && hitResult.getType().equals(HitResult.Type.BLOCK)
                && hitResult instanceof BlockHitResult hit) {
            return hit.getBlockPos();
        }
        return null;
    }

    @Nullable
    public static BlockPos getTargetedBlock() {
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (hitResult != null && hitResult.getType().equals(HitResult.Type.BLOCK)
                && hitResult instanceof BlockHitResult hit) {
            BlockPos pos = hit.getBlockPos();
            Direction direction = hit.getDirection();
            if (direction == Direction.UP || direction == Direction.DOWN) {
                pos = pos.relative(direction);
            }
            return pos;
        }
        return null;
    }

    public static long gameTime() {
        Level level = Minecraft.getInstance().level;
        return level != null ? level.getGameTime() : 0;
    }

    public static boolean isInventoryKey(int keyCode, int scanCode) {
        return Minecraft.getInstance().options.keyInventory.matches(keyCode, scanCode);
    }

    public static boolean isLocalPlayer(UUID uuid) {
        Player player = Minecraft.getInstance().player;
        return player != null && player.getUUID().equals(uuid);
    }

    public static boolean isChinese() {
        return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("zh");
    }
}
