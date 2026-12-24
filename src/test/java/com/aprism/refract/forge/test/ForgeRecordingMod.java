package com.aprism.refract.forge.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.registries.RegisterEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Test fixture Forge mod entrypoint (v26.10-Alpha.2). Records construction
 * and the Forge lifecycle events delivered through the injected mod bus; the
 * command event is observed on the global bus when one is installed.
 *
 * @author AprismLab@StarsailsClover
 */
@Mod("forgemod")
public final class ForgeRecordingMod {

    private static volatile boolean constructed;
    private final IEventBus bus;
    private final List<String> events = new ArrayList<>();

    public static void resetGlobal() {
        constructed = false;
    }

    public static boolean wasConstructed() {
        return constructed;
    }

    public ForgeRecordingMod(IEventBus bus) {
        constructed = true;
        this.bus = bus;
        events.add("construct");
        IEventBus global = MinecraftForge.EVENT_BUS;
        if (global != null) {
            global.addListener(RegisterCommandsEvent.class,
                    e -> events.add("RegisterCommandsEvent"));
        }
    }

    public IEventBus getInjectedBus() {
        return bus;
    }

    public List<String> getEvents() {
        return List.copyOf(events);
    }

    @SubscribeEvent
    public void onRegister(RegisterEvent event) {
        events.add("RegisterEvent:" + event.getRegistryKey().location());
    }

    @SubscribeEvent
    public void onCommonSetup(FMLCommonSetupEvent event) {
        events.add("FMLCommonSetupEvent");
    }

    @SubscribeEvent
    public void onEnqueue(InterModEnqueueEvent event) {
        events.add("InterModEnqueueEvent");
    }

    @SubscribeEvent
    public void onProcess(InterModProcessEvent event) {
        events.add("InterModProcessEvent");
    }

    @SubscribeEvent
    public void onClientSetup(FMLClientSetupEvent event) {
        events.add("FMLClientSetupEvent");
    }

    @SubscribeEvent
    public void onLoadComplete(FMLLoadCompleteEvent event) {
        events.add("FMLLoadCompleteEvent");
    }
}