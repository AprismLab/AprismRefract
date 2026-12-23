package com.aprism.refract.forge.test;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Test fixture: static FORGE-bus subscriber discovered by
 * {@code @Mod.EventBusSubscriber} scanning (v26.10-Alpha.9).
 */
@Mod.EventBusSubscriber(modid = "forgemod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ForgeBusSubscriber {

    public static final AtomicInteger COMMANDS_COUNT = new AtomicInteger();

    private ForgeBusSubscriber() {
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        COMMANDS_COUNT.incrementAndGet();
    }

    public static void reset() {
        COMMANDS_COUNT.set(0);
    }
}