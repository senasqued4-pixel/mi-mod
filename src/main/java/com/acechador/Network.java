package com.acechador;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class Network {
    public static final ResourceLocation JUMPSCARE = AcechadorMod.id("jumpscare");

    public static void sendJumpscare(ServerPlayer p) {
        ServerPlayNetworking.send(p, JUMPSCARE, PacketByteBufs.empty());
    }
}
