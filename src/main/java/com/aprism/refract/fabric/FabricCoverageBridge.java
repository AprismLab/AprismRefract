package com.aprism.refract.fabric;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import com.aprism.api.AprismEvent;
import com.aprism.api.AprismEventBus;
import com.aprism.api.AprismEventListener;
import com.aprism.api.AprismRegistry;
import com.aprism.api.EventPriority;
import com.aprism.api.ExtensionContext;
import com.aprism.api.commands.CommandRegistration;
import com.aprism.api.commands.CommandSpec;
import com.aprism.api.keybinding.KeyBindingRegistry;
import com.aprism.api.keybinding.KeyBindingSpec;
import com.aprism.api.networking.NetworkDirection;
import com.aprism.api.networking.NetworkListener;
import com.aprism.api.networking.NetworkPacket;
import com.aprism.api.networking.NetworkRegistry;
import com.aprism.api.networking.PacketChannel;
import com.aprism.api.registry.BlockContent;
import com.aprism.api.registry.EntityContent;
import com.aprism.api.registry.ItemContent;
import com.aprism.api.registry.ResourceKey;
import com.aprism.api.registry.TypedRegistry;
import com.aprism.api.resourcereload.ResourceReloadListener;
import com.aprism.api.resourcereload.ResourceReloadRegistry;
import com.aprism.loader.hostinterop.AdapterReport;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Fabric loader coverage bridge (v26.10-Alpha.1). Translates the Fabric
 * mod surface onto Aprism's live parity services:
 *
 * <ul>
 *   <li>commands -&gt; {@link CommandRegistration}</li>
 *   <li>key mappings -&gt; {@link KeyBindingRegistry}</li>
 *   <li>content registries -&gt; typed item/block/entity registries</li>
 *   <li>event callbacks -&gt; {@link AprismEventBus}</li>
 *   <li>payload networking -&gt; {@link NetworkRegistry}</li>
 *   <li>resource reload -&gt; {@link ResourceReloadRegistry}</li>
 * </ul>
 *
 * <p>Every registration returns an {@link AdapterReport}: accepted ids are
 * reported, refusals carry a stable code instead of a silent no-op. When the
 * runtime does not share a required service the bridge fails closed with
 * {@link AdapterReport.Code#CAPABILITY_UNAVAILABLE}.
 *
 * @author AprismLab@StarsailsClover
 */
public final class FabricCoverageBridge {

    private static final Logger LOG =
            Logger.getLogger(FabricCoverageBridge.class.getName());

    private record Services(
            AprismEventBus eventBus,
            AprismRegistry registry,
            CommandRegistration commands,
            KeyBindingRegistry keyBindings,
            NetworkRegistry networking,
            ResourceReloadRegistry resourceReload,
            TypedRegistry<ItemContent> items,
            TypedRegistry<BlockContent> blocks,
            TypedRegistry<EntityContent> entities) {
    }

    private static volatile Services services;
    private static final Map<String, PacketChannel> CHANNELS = new ConcurrentHashMap<>();

    private FabricCoverageBridge() {
    }

    /**
     * Captures the live host services from an extension context.
     *
     * @param context the Fabric-Support extension context
     */
    public static synchronized void install(ExtensionContext context) {
        if (context == null) {
            throw new IllegalArgumentException("context required");
        }
        CHANNELS.clear();
        services = new Services(
                context.getEventBus(),
                context.getRegistry(),
                resolve(context::getCommandRegistration),
                resolve(context::getKeyBindingRegistry),
                resolve(context::getNetworkRegistry),
                resolve(context::getResourceReloadRegistry),
                resolve(context::getItemRegistry),
                resolve(context::getBlockRegistry),
                resolve(context::getEntityRegistry));
    }

    /** Drops the captured services and channel cache (shutdown / tests). */
    public static synchronized void reset() {
        services = null;
        CHANNELS.clear();
    }

    private static <T> T resolve(java.util.function.Supplier<T> getter) {
        try {
            return getter.get();
        } catch (UnsupportedOperationException unavailable) {
            return null;
        }
    }

    private static Services current() {
        Services snapshot = services;
        if (snapshot == null) {
            throw new IllegalStateException("FabricCoverageBridge is not installed");
        }
        return snapshot;
    }

    private static AdapterReport accepted(String id) {
        return new AdapterReport(java.util.List.of(id), java.util.List.of());
    }

    private static AdapterReport refused(String id, AdapterReport.Code code, String detail) {
        return new AdapterReport(java.util.List.of(),
                java.util.List.of(new AdapterReport.Refusal(id, code, detail)));
    }

    private static AdapterReport.Code classify(RuntimeException failure) {
        String message = failure.getMessage() == null ? "" : failure.getMessage().toLowerCase();
        if (message.contains("window")) {
            return AdapterReport.Code.SURFACE_CLOSED;
        }
        if (message.contains("duplicate") || message.contains("already")) {
            return AdapterReport.Code.DUPLICATE_ID;
        }
        return AdapterReport.Code.HOST_REJECTED;
    }

    // ---------------------------------------------------------------- commands

    /**
     * Registers one Fabric command spec into the live command window.
     *
     * @param name command name
     * @param description command description
     * @param handler execution handler object
     * @return accepted/refused report
     */
    public static AdapterReport registerCommand(String name, String description, Object handler) {
        CommandRegistration registration = current().commands();
        if (registration == null) {
            return refused(name, AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                    "command registration service unavailable");
        }
        if (!registration.isWindowOpen()) {
            return refused(name, AdapterReport.Code.SURFACE_CLOSED,
                    "command registration window is closed");
        }
        try {
            registration.register(new CommandSpec(name, description, handler));
            return accepted(name);
        } catch (RuntimeException failure) {
            return refused(name, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    // ------------------------------------------------------------- key bindings

    /**
     * Registers one key mapping into the live registration window.
     *
     * @param id binding id
     * @param category settings category label
     * @param defaultKeyCode GLFW key code (0 = unbound)
     * @return accepted/refused report
     */
    public static AdapterReport registerKeyBinding(String id, String category,
            int defaultKeyCode) {
        KeyBindingRegistry registry = current().keyBindings();
        if (registry == null) {
            return refused(id, AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                    "key-binding registry unavailable");
        }
        if (!registry.isWindowOpen()) {
            return refused(id, AdapterReport.Code.SURFACE_CLOSED,
                    "key-binding registration window is closed");
        }
        try {
            registry.register(new KeyBindingSpec(id, category, defaultKeyCode));
            return accepted(id);
        } catch (RuntimeException failure) {
            return refused(id, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    // --------------------------------------------------------------- registries

    /** Registers an item into the typed item registry. */
    public static AdapterReport registerItem(String namespace, String name, int maxStack) {
        return registerTyped(current().items(), namespace, name,
                key -> new ItemContent(key, maxStack));
    }

    /** Registers a block into the typed block registry. */
    public static AdapterReport registerBlock(String namespace, String name,
            float hardness, float resistance, int luminance) {
        return registerTyped(current().blocks(), namespace, name,
                key -> new BlockContent(key, hardness, resistance, luminance));
    }

    /** Registers an entity into the typed entity registry. */
    public static AdapterReport registerEntity(String namespace, String name,
            String factoryClass, boolean clientTracked) {
        return registerTyped(current().entities(), namespace, name,
                key -> new EntityContent(key, factoryClass, clientTracked));
    }

    private static <T> AdapterReport registerTyped(TypedRegistry<T> registry,
            String namespace, String name, java.util.function.Function<ResourceKey, T> factory) {
        String combined = namespace + ":" + name;
        if (registry == null) {
            return refused(combined, AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                    "typed registry unavailable");
        }
        try {
            ResourceKey key = new ResourceKey(namespace, name);
            registry.register(key, factory.apply(key));
            return accepted(combined);
        } catch (RuntimeException failure) {
            return refused(combined, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    // ------------------------------------------------------------------ events

    /** Registers a typed Aprism event listener at NORMAL priority. */
    public static <E extends AprismEvent> AdapterReport registerEventListener(
            Class<E> eventType, AprismEventListener<E> listener) {
        return registerEventListener(eventType, listener, EventPriority.NORMAL);
    }

    /** Registers a typed Aprism event listener at an explicit priority. */
    public static <E extends AprismEvent> AdapterReport registerEventListener(
            Class<E> eventType, AprismEventListener<E> listener, EventPriority priority) {
        String id = eventType == null ? "event:null" : "event:" + eventType.getName();
        AprismEventBus eventBus = current().eventBus();
        if (eventBus == null) {
            return refused(id, AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                    "event bus unavailable");
        }
        try {
            eventBus.register(eventType, listener, priority);
            return accepted(id);
        } catch (RuntimeException failure) {
            return refused(id, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    /** Unregisters a typed Aprism event listener. */
    public static <E extends AprismEvent> void unregisterEventListener(
            Class<E> eventType, AprismEventListener<E> listener) {
        current().eventBus().unregister(eventType, listener);
    }

    /** Posts an event onto the shared event bus. */
    public static void postEvent(AprismEvent event) {
        current().eventBus().post(event);
    }

    // ---------------------------------------------------------------- payloads

    /**
     * Registers a payload channel and subscribes its listener.
     *
     * @param channelId namespaced channel id ({@code namespace:name})
     * @param description human-readable description
     * @param listener inbound packet listener
     * @return accepted/refused report
     */
    public static AdapterReport registerPayloadChannel(String channelId,
            String description, NetworkListener listener) {
        NetworkRegistry networking = current().networking();
        if (networking == null) {
            return refused(channelId, AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                    "networking registry unavailable");
        }
        try {
            PacketChannel channel = new PacketChannel(channelId, description);
            networking.registerChannel(channel);
            CHANNELS.put(channelId, channel);
            if (listener != null) {
                networking.addListener(channelId, listener);
            }
            return accepted(channelId);
        } catch (RuntimeException failure) {
            return refused(channelId, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    /** Sends a payload over a channel registered through this bridge. */
    public static boolean sendPayload(String channelId, byte[] payload,
            NetworkDirection direction) {
        NetworkRegistry networking = current().networking();
        PacketChannel channel = CHANNELS.get(channelId);
        if (networking == null || channel == null) {
            return false;
        }
        return networking.send(new NetworkPacket(channel, payload), direction);
    }

    /** Delivers an inbound payload to the channel's listeners. */
    public static boolean deliverPayload(String channelId, byte[] payload,
            NetworkDirection direction) {
        NetworkRegistry networking = current().networking();
        PacketChannel channel = CHANNELS.get(channelId);
        if (networking == null || channel == null) {
            return false;
        }
        networking.deliver(new NetworkPacket(channel, payload), direction);
        return true;
    }

    // ---------------------------------------------------------- resource reload

    /** Registers a resource-reload listener into the live window. */
    public static AdapterReport registerResourceReloadListener(
            ResourceReloadListener listener) {
        String id = listener == null ? "resource:null" : listener.getClass().getName();
        ResourceReloadRegistry registry = current().resourceReload();
        if (registry == null) {
            return refused(id, AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                    "resource-reload registry unavailable");
        }
        if (!registry.isWindowOpen()) {
            return refused(id, AdapterReport.Code.SURFACE_CLOSED,
                    "resource-reload registration window is closed");
        }
        try {
            registry.register(listener);
            return accepted(id);
        } catch (RuntimeException failure) {
            return refused(id, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    /** Fires all registered resource-reload listeners fail-safely. */
    public static boolean fireResourceReload() {
        ResourceReloadRegistry registry = current().resourceReload();
        if (registry == null) {
            return false;
        }
        registry.fireReload();
        return true;
    }

    /**
     * @return the shared generic Aprism registry, or null when not installed
     */
    public static AprismRegistry registry() {
        Services snapshot = services;
        return snapshot == null ? null : snapshot.registry();
    }
}