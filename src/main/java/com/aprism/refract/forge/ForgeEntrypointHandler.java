package com.aprism.refract.forge;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.aprism.api.AprismPhase;
import com.aprism.loader.LoadedModContainer;
import com.aprism.loader.loaderext.LoaderEntrypointHandler;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.registries.RegisterEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge entrypoint-dispatch handler (v26.10-Alpha.2).
 *
 * <p>Lifecycle mapping:
 * <ul>
 *   <li>INIT → construct {@code @Mod} class + mod-bus {@link RegisterEvent}
 *       stream (one per supported registry) +
 *       {@link FMLCommonSetupEvent}</li>
 *   <li>SETUP → global-bus {@link RegisterCommandsEvent} once per lifecycle +
 *       mod-bus {@link InterModEnqueueEvent}</li>
 *   <li>COMPLETE → mod-bus {@link InterModProcessEvent}</li>
 *   <li>CLIENT → mod-bus {@link FMLClientSetupEvent} then
 *       {@link FMLLoadCompleteEvent}</li>
 *   <li>PREINIT/SERVER → no Forge lifecycle equivalent</li>
 * </ul>
 *
 * <p>Commands are fired at SETUP start because the host command window is
 * open from INIT until the COMPLETE phase freezes it; all mods have completed
 * INIT at that point and their global-bus listeners are registered.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeEntrypointHandler implements LoaderEntrypointHandler {

    /** The Forge loader key reserved in Aprism FACT.md 9.14. */
    public static final String FORGE_KEY = "Fo";

    private static final Logger LOG = Logger.getLogger(ForgeEntrypointHandler.class.getName());

    /** Per-container event bus reference, keyed by mod container identity. */
    private static final Map<LoadedModContainer, ForgeEventBus> BUS_MAP = new WeakHashMap<>();

    private boolean commandsEventPosted;

    @Override
    public String loaderKey() {
        return FORGE_KEY;
    }

    @Override
    public boolean isExclusive() {
        return true;
    }

    // GitHub@AprismLab | AprismLab@StarsailsClover
    @Override
    public void invoke(LoadedModContainer container, AprismPhase phase) {
        Thread current = Thread.currentThread();
        ClassLoader previousTccl = current.getContextClassLoader();
        current.setContextClassLoader(getClass().getClassLoader());
        try {
            dispatch(container, phase);
        } finally {
            current.setContextClassLoader(previousTccl);
        }
    }

    private void dispatch(LoadedModContainer container, AprismPhase phase) {
        switch (phase) {
            case INIT -> initMod(container);
            case SETUP -> {
                postCommandsEventOnce();
                fireLifecycleEvent(container, new InterModEnqueueEvent());
            }
            case COMPLETE -> fireLifecycleEvent(container, new InterModProcessEvent());
            case CLIENT -> {
                fireLifecycleEvent(container, new FMLClientSetupEvent());
                fireLifecycleEvent(container, new FMLLoadCompleteEvent());
            }
            case PREINIT, SERVER -> { /* no Forge lifecycle equivalent */ }
        }
    }

    /**
     * Constructs the mod on first INIT, posts the mod-bus registry event, then
     * posts FMLCommonSetupEvent. Repeated INIT only fires the setup event.
     */
    private void initMod(LoadedModContainer container) {
        if (container.getInstance() == null) {
            List<String> modClasses = ForgeEntrypointBridge.findModClasses(
                    container.getSourcePath(), container.getId());
            if (modClasses.isEmpty()) {
                LOG.warning("Forge mod " + container.getId()
                        + " has no @Mod entrypoint class; skipping");
                return;
            }
            try {
                Class<?> clazz = Class.forName(modClasses.get(0), true,
                        getClass().getClassLoader());
                ForgeEventBus bus = new ForgeEventBus();
                Object instance = ForgeEntrypointBridge.construct(
                        clazz, bus, container.getId());
                // Forge registers the @Mod instance itself on the mod bus so
                // @SubscribeEvent methods declared on the entrypoint run.
                bus.register(instance);
                container.setInstance(instance);
                BUS_MAP.put(container, bus);
                commandsEventPosted = false;
                registerEventSubscribers(container, bus);
                // Alpha.8: direct RegisterEvent.register(String, T) helpers
                // resolve the owning mod id through the active context.
                ModLoadingContext.enter(new ModContainer(container.getId()), bus);
                try {
                    RegisterEvent.postForSupportedRegistries(bus);
                    bus.post(new FMLCommonSetupEvent());
                } finally {
                    ModLoadingContext.exit();
                }
            } catch (ClassNotFoundException e) {
                throw new RuntimeException("Failed to load Forge entrypoint for "
                        + container.getId(), e);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Forge mod " + container.getId()
                        + " failed to construct during INIT", e);
            }
        } else {
            fireLifecycleEvent(container, new FMLCommonSetupEvent());
        }
    }

    /**
     * Registers classes annotated with {@code @Mod.EventBusSubscriber} on the
     * selected bus (v26.10-Alpha.9). MOD subscribers use the mod bus; FORGE
     * subscribers use the global bus when installed. Distribution-side filters
     * come from the annotation's Dist[] value (default both sides).
     */
    private void registerEventSubscribers(LoadedModContainer container,
            ForgeEventBus modBus) {
        List<ForgeEntrypointBridge.EventBusSubscriberClass> subscribers;
        try {
            subscribers = ForgeEntrypointBridge.findEventBusSubscribers(
                    container.getSourcePath(), container.getId());
        } catch (RuntimeException failure) {
            LOG.log(Level.WARNING, "Failed to scan @Mod.EventBusSubscriber for "
                    + container.getId(), failure);
            return;
        }
        String side = FMLEnvironment.dist == Dist.DEDICATED_SERVER
                ? "DEDICATED_SERVER" : "CLIENT";
        for (ForgeEntrypointBridge.EventBusSubscriberClass subscriber : subscribers) {
            if (!subscriber.dists().isEmpty() && !subscriber.dists().contains(side)) {
                continue;
            }
            try {
                Class<?> subscriberClass = Class.forName(subscriber.className(), true,
                        getClass().getClassLoader());
                if ("MOD".equalsIgnoreCase(subscriber.bus())) {
                    modBus.register(subscriberClass);
                } else {
                    IEventBus global = MinecraftForge.EVENT_BUS;
                    if (global == null) {
                        LOG.warning("FORGE bus unavailable for @Mod.EventBusSubscriber "
                                + subscriber.className());
                        continue;
                    }
                    global.register(subscriberClass);
                }
            } catch (ClassNotFoundException | LinkageError failure) {
                LOG.log(Level.WARNING, "Failed to register @Mod.EventBusSubscriber "
                        + subscriber.className(), failure);
            }
        }
    }

    private void postCommandsEventOnce() {
        if (commandsEventPosted) {
            return;
        }
        commandsEventPosted = true;
        IEventBus global = MinecraftForge.EVENT_BUS;
        if (global != null) {
            global.post(new RegisterCommandsEvent());
        }
    }

    private void fireLifecycleEvent(LoadedModContainer container, Event event) {
        if (container.getInstance() == null) {
            return;
        }
        ForgeEventBus bus = BUS_MAP.get(container);
        if (bus != null) {
            bus.post(event);
        }
    }
}