package com.aprism.refract.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.IEventBusInvokeDispatcher;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ModLoadingStage;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.ParallelDispatchEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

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
    void contentRegistrationExposesOfficialBinaryDescriptors() throws Exception {
        Method create = DeferredRegister.class.getMethod(
                "create", IForgeRegistry.class, String.class);
        assertEquals(DeferredRegister.class, create.getReturnType());
        assertEquals(RegistryObject.class, DeferredRegister.class.getMethod(
                "register", String.class, Supplier.class).getReturnType());
        assertEquals(void.class, DeferredRegister.class.getMethod(
                "register", IEventBus.class).getReturnType());
        assertEquals(Collection.class, DeferredRegister.class.getMethod(
                "getEntries").getReturnType());

        assertTrue(Supplier.class.isAssignableFrom(RegistryObject.class));
        assertEquals(Object.class, RegistryObject.class.getMethod("get").getReturnType());
        assertEquals(boolean.class, RegistryObject.class.getMethod("isPresent").getReturnType());
        assertEquals(void.class, RegistryObject.class.getMethod(
                "ifPresent", Consumer.class).getReturnType());
        assertEquals(RegistryObject.class, RegistryObject.class.getMethod(
                "filter", Predicate.class).getReturnType());
        assertEquals(Optional.class, RegistryObject.class.getMethod(
                "map", Function.class).getReturnType());
        assertEquals(Optional.class, RegistryObject.class.getMethod(
                "flatMap", Function.class).getReturnType());
        assertEquals(Supplier.class, RegistryObject.class.getMethod(
                "lazyMap", Function.class).getReturnType());
        assertEquals(Object.class, RegistryObject.class.getMethod(
                "orElse", Object.class).getReturnType());
        assertEquals(Object.class, RegistryObject.class.getMethod(
                "orElseGet", Supplier.class).getReturnType());
        assertEquals(Object.class, RegistryObject.class.getMethod(
                "orElseThrow", Supplier.class).getReturnType());
        assertEquals(Stream.class, RegistryObject.class.getMethod("stream").getReturnType());
        assertNotNull(RegistryObject.class.getMethod("equals", Object.class));
        assertNotNull(RegistryObject.class.getMethod("hashCode"));

        assertEquals(IForgeRegistry.class,
                ForgeRegistries.class.getField("ITEMS").getType());
        assertEquals(IForgeRegistry.class,
                ForgeRegistries.class.getField("BLOCKS").getType());
        assertEquals(IForgeRegistry.class,
                ForgeRegistries.class.getField("ENTITY_TYPES").getType());
        assertTrue(IModBusEvent.class.isAssignableFrom(RegisterEvent.class));
    }

    @Test
    void javaContextIsExtensibleModLoadingContextAndSupportsInjectionCtor()
            throws Exception {
        assertTrue(ModLoadingContext.class.isAssignableFrom(
                FMLJavaModLoadingContext.class));
        assertNotNull(FMLJavaModLoadingContext.class.getConstructor(
                ModContainer.class, IEventBus.class));
    }

    @Test
    void configRegistrationExposesOfficialIConfigSpecDescriptors() throws Exception {
        assertTrue(IConfigSpec.class.isAssignableFrom(ForgeConfigSpec.class));
        assertEquals(void.class, ModLoadingContext.class.getMethod(
                "registerConfig", ModConfig.Type.class, IConfigSpec.class)
                .getReturnType());
        assertNotNull(ModLoadingContext.class.getMethod("registerConfig",
                ModConfig.Type.class, IConfigSpec.class, String.class));
        assertEquals("toml", ModConfig.Type.COMMON.extension());
        assertNotNull(ForgeConfigSpec.Builder.class.getMethod(
                "comment", String.class));
        assertNotNull(ForgeConfigSpec.Builder.class.getMethod(
                "comment", String[].class));
        assertNotNull(ForgeConfigSpec.Builder.class.getMethod(
                "defineInRange", String.class, int.class, int.class, int.class));
    }

    @Test
    void mcTypedRegistryAndRegisterEventDescriptorsMatchOfficialShape() throws Exception {
        assertEquals(DeferredRegister.class, DeferredRegister.class.getMethod(
                "create", ResourceKey.class, String.class).getReturnType());
        assertEquals(DeferredRegister.class, DeferredRegister.class.getMethod(
                "createOptional", ResourceKey.class, String.class).getReturnType());
        assertEquals(DeferredRegister.class, DeferredRegister.class.getMethod(
                "create", ResourceLocation.class, String.class).getReturnType());
        assertEquals(DeferredRegister.class, DeferredRegister.class.getMethod(
                "createOptional", ResourceLocation.class, String.class).getReturnType());
        assertEquals(ResourceLocation.class,
                RegistryObject.class.getMethod("getId").getReturnType());
        assertEquals(ResourceKey.class,
                RegistryObject.class.getMethod("getKey").getReturnType());
        assertNotNull(RegisterEvent.class.getMethod("register",
                ResourceKey.class, ResourceLocation.class, Supplier.class));
        assertNotNull(RegisterEvent.class.getMethod("register",
                ResourceKey.class, Consumer.class));
        assertNotNull(RegisterEvent.RegisterHelper.class.getMethod(
                "register", String.class, Object.class));
        assertNotNull(RegisterEvent.RegisterHelper.class.getMethod(
                "register", ResourceKey.class, Object.class));
        assertNotNull(RegisterEvent.RegisterHelper.class.getMethod(
                "register", ResourceLocation.class, Object.class));
        assertEquals(ResourceKey.class,
                RegisterEvent.class.getMethod("getRegistryKey").getReturnType());
        assertEquals(IForgeRegistry.class,
                RegisterEvent.class.getMethod("getForgeRegistry").getReturnType());
        assertEquals(Registry.class,
                RegisterEvent.class.getMethod("getVanillaRegistry").getReturnType());
    }

    @Test
    void eventBusSubscriberAnnotationMatchesOfficialShape() throws Exception {
        assertNotNull(Mod.EventBusSubscriber.class.getMethod("value"));
        assertNotNull(Mod.EventBusSubscriber.class.getMethod("modid"));
        assertNotNull(Mod.EventBusSubscriber.class.getMethod("bus"));
        assertEquals(Dist[].class, Mod.EventBusSubscriber.class.getMethod("value")
                .getReturnType());
        assertEquals("FORGE", Mod.EventBusSubscriber.Bus.FORGE.name());
        assertEquals("MOD", Mod.EventBusSubscriber.Bus.MOD.name());
    }
}