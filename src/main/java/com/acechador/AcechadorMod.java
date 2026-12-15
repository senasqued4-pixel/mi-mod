package com.acechador;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import software.bernie.geckolib.GeckoLib;

public class AcechadorMod implements ModInitializer {
    public static final String ID = "acechador";

    public static final EntityType<StalkerEntity> STALKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("stalker"),
            EntityType.Builder.of(StalkerEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.95F).clientTrackingRange(8).noSave().build("stalker"));

    public static final Item PIZZA = item("pizza",
            new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationMod(0.8F).build())));
    public static final Item WEAPON = item("arma", new SwordItem(Tiers.IRON, 4, -2.4F, new Item.Properties()));
    public static final Item EGG = item("stalker_spawn_egg",
            new SpawnEggItem(STALKER, 0x101010, 0xEEEEEE, new Item.Properties()));

    public static final SoundEvent AMBIENT = sound("ambient");
    public static final SoundEvent CHASE = sound("chase");
    public static final SoundEvent SCREAM = sound("scream");

    public static ResourceLocation id(String path) { return new ResourceLocation(ID, path); }

    private static Item item(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    private static SoundEvent sound(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id(name), SoundEvent.createVariableRangeEvent(id(name)));
    }

    @Override
    public void onInitialize() {
        GeckoLib.initialize();
        Config.load();
        FabricDefaultAttributeRegistry.register(STALKER, StalkerEntity.attributes());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(e -> e.accept(PIZZA));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(WEAPON));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(e -> e.accept(EGG));
        Haunting.register();
    }
}
