package com.aprism.refract.forge.test;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Test fixture: static MOD-bus subscriber discovered by
 * {@code @Mod.EventBusSubscriber} scanning (v26.10-Alpha.9).
 */
@Mod.EventBusSubscriber(modid = "forgemod", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModBusSubscriber {

    public static final AtomicInteger SETUP_COUNT = new AtomicInteger();

    private ModBusSubscriber() {
    }

    @SubscribeEvent
    public static void onSetup(FMLCommonSetupEvent event) {
        SETUP_COUNT.incrementAndGet();
    }

    public static void reset() {
        SETUP_COUNT.set(0);
    }
}