package com.aprism.refract.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.IEventBusInvokeDispatcher;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ModLoadingStage;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.ParallelDispatchEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Binary-shape regression tests for the official Forge 1.21.4 (54.1.6 /
 * EventBus 6.2.33) API descriptors that real official-compiled mods call
 * (v26.10-Alpha.3). These complements the live officialforge binary probe.
 *
 * @author AprismLab@StarsailsClover
 */
class ForgeOfficialApiShapeTest {

    @Test
    void iEventBusExposesOfficialEventBus6Descriptors() throws Exception {
        Method consumerDefault = IEventBus.class.getMethod(
                "addListener", Consumer.class);
        assertEquals(void.class, consumerDefault.getReturnType());
        assertNotNull(IEventBus.class.getMethod(
                "addListener", EventPriority.class, Consumer.class));
        assertNotNull(IEventBus.class.getMethod(
                "addListener", EventPriority.class, boolean.class, Consumer.class));
        assertNotNull(IEventBus.class.getMethod(
                "addListener", EventPriority.class, boolean.class, Class.class, Consumer.class));
        assertNotNull(IEventBus.class.getMethod("addGenericListener", Class.class, Consumer.class));
        assertNotNull(IEventBus.class.getMethod("addGenericListener",
                Class.class, EventPriority.class, Consumer.class));
        assertNotNull(IEventBus.class.getMethod("addGenericListener",
                Class.class, EventPriority.class, boolean.class, Consumer.class));
        assertNotNull(IEventBus.class.getMethod("addGenericListener",
                Class.class, EventPriority.class, boolean.class, Class.class, Consumer.class));
        assertEquals(boolean.class,
                IEventBus.class.getMethod("post", Event.class).getReturnType());
        assertNotNull(IEventBus.class.getMethod(
                "post", Event.class, IEventBusInvokeDispatcher.class));
        assertNotNull(IEventBus.class.getMethod("fire", Event.class));
        assertNotNull(IEventBus.class.getMethod("unregister", Object.class));
        assertNotNull(IEventBus.class.getMethod("shutdown"));
        assertNotNull(IEventBus.class.getMethod("start"));
    }

    @Test
    void lifecycleEventsExposeParallelDispatchAndCompletableFutureEnqueueWork()
            throws Exception {
        assertTrue(ParallelDispatchEvent.class.isAssignableFrom(FMLCommonSetupEvent.class));
        assertNotNull(FMLCommonSetupEvent.class.getConstructor(
                ModContainer.class, ModLoadingStage.class));
        Method runnable = FMLCommonSetupEvent.class.getMethod(
                "enqueueWork", Runnable.class);
        assertEquals(CompletableFuture.class, runnable.getReturnType());
        Method supplier = FMLCommonSetupEvent.class.getMethod(
                "enqueueWork", Supplier.class);
        assertEquals(CompletableFuture.class, supplier.getReturnType());

        AtomicBoolean ran = new AtomicBoolean();
        CompletableFuture<Void> future = new FMLCommonSetupEvent()
                .enqueueWork(() -> ran.set(true));
        assertTrue(future.isDone());
        assertTrue(ran.get());
    }

    @Test
    void eventAndPriorityExposeOfficialPhaseAndMonitorSurface() throws Exception {
        Event event = new Event();
        event.setPhase(EventPriority.MONITOR);
        assertEquals(EventPriority.MONITOR, event.getPhase());
        assertNotNull(Event.class.getMethod("cancel"));
        assertNotNull(Event.class.getMethod("getPhase"));
        assertNotNull(Event.class.getMethod("setPhase", EventPriority.class));
        assertEquals(EventPriority.MONITOR, EventPriority.valueOf("MONITOR"));
    }

    @Test
    void javaContextIsExtensibleModLoadingContextAndSupportsInjectionCtor()
            throws Exception {
        assertTrue(ModLoadingContext.class.isAssignableFrom(
                FMLJavaModLoadingContext.class));
        assertNotNull(FMLJavaModLoadingContext.class.getConstructor(
                ModContainer.class, IEventBus.class));
    }
}