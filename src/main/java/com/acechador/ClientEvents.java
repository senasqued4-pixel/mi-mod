package com.acechador;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ClientEvents implements ClientModInitializer {
    private static int ticks = 0;
    private static StalkerEntity dummy;

    public static void startJumpscare() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        dummy = AcechadorMod.STALKER.create(mc.level);
        ticks = 35;
        mc.setScreen(null);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(AcechadorMod.SCREAM, 1.0F, 1.0F));
    }

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(AcechadorMod.STALKER, Renderer::new);
        ClientPlayNetworking.registerGlobalReceiver(Network.JUMPSCARE,
                (client, handler, buf, sender) -> client.execute(ClientEvents::startJumpscare));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (ticks > 0 && --ticks == 0) dummy = null;
        });
        HudRenderCallback.EVENT.register((g, delta) -> draw(g));
    }

    public static class Renderer extends GeoEntityRenderer<StalkerEntity> {
        public Renderer(EntityRendererProvider.Context ctx) {
            super(ctx, new DefaultedEntityGeoModel<>(AcechadorMod.id("stalker")));
        }
    }

    private static void draw(GuiGraphics g) {
        if (ticks <= 0 || dummy == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF000000);
        int shake = (ticks % 2 == 0 ? 1 : -1) * 8;
        int scale = (int) (h * (0.8F + (35 - ticks) * 0.012F));
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, w / 2 + shake, (int) (h * 0.45F + scale * 1.65F), scale, 0, 0, dummy);
        if (ticks % 6 < 2) g.fill(0, 0, w, h, 0x55AA0000);
    }
}
