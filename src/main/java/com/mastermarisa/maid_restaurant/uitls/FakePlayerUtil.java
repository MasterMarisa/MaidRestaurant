package com.mastermarisa.maid_restaurant.uitls;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.UUID;

public class FakePlayerUtil {
    public static final GameProfile fakePlayerProfile = new GameProfile(UUID.randomUUID(),"Restaurant Fake Player");

    public static FakePlayer getPlayer(ServerLevel level) {
        FakePlayer fakePlayer = FakePlayerFactory.get(level, fakePlayerProfile);
        fakePlayer.getInventory().clearContent();
        return fakePlayer;
    }
}