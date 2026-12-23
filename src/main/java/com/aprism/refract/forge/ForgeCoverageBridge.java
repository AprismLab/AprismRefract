package com.aprism.refract.forge;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

import com.aprism.api.ExtensionContext;
import com.aprism.api.commands.CommandRegistration;
import com.aprism.api.commands.CommandSpec;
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
import com.aprism.loader.AprismRuntime;
import com.aprism.loader.hostinterop.AdapterReport;

import net.minecraftforge.fml.config.ModConfig;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge loader coverage bridge (v26.10-Alpha.2). Translates the Forge
 * extensions' shim surface onto Aprism's live parity services:
 *
 * <ul>
 *   <li>commands -&gt; {@link CommandRegistration}</li>
 *   <li>DeferredRegister content -&gt; typed item/block/entity registries</li>
 *   <li>payload channels -&gt; {@link NetworkRegistry}</li>
 *   <li>resource reload -&gt; {@link ResourceReloadRegistry}</li>
 *   <li>mod configs -&gt; extension-local config registry and persistence</li>
 * </ul>
 *
 * <p>Every registration returns an {@link AdapterReport}; refusals carry a
 * stable code instead of a silent no-op. Missing host services fail closed
 * with {@link AdapterReport.Code#CAPABILITY_UNAVAILABLE}.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeCoverageBridge {

    private static final Logger LOG =
            Logger.getLogger(ForgeCoverageBridge.class.getName());

    private record Services(
            CommandRegistration commands,
            NetworkRegistry networking,
            ResourceReloadRegistry resourceReload,
            TypedRegistry<ItemContent> items,
            TypedRegistry<BlockContent> blocks,
            TypedRegistry<EntityContent> entities) {
    }

    private static volatile Services services;
    private static final Map<String, PacketChannel> CHANNELS = new ConcurrentHashMap<>();
    private static final List<ModConfig> CONFIGS = new CopyOnWriteArrayList<>();

    private ForgeCoverageBridge() {
    }

    /**
     * Captures the live host services from an extension context.
     *
     * @param context the Forge-Support extension context
     */
    public static synchronized void install(ExtensionContext context) {
        if (context == null) {
            throw new IllegalArgumentException("context required");
        }
        CHANNELS.clear();
        CONFIGS.clear();
        services = new Services(
                resolve(context::getCommandRegistration),
                resolve(context::getNetworkRegistry),
                resolve(context::getResourceReloadRegistry),
                resolve(context::getItemRegistry),
                resolve(context::getBlockRegistry),
                resolve(context::getEntityRegistry));
    }

    /** Drops captured services, channels and configs (shutdown / tests). */
    public static synchronized void reset() {
        services = null;
        CHANNELS.clear();
        CONFIGS.clear();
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
            throw new IllegalStateException("ForgeCoverageBridge is not installed");
        }
        return snapshot;
    }

    private static AdapterReport accepted(String id) {
        return new AdapterReport(List.of(id), List.of());
    }

    private static AdapterReport refused(String id, AdapterReport.Code code, String detail) {
        return new AdapterReport(List.of(),
                List.of(new AdapterReport.Refusal(id, code, detail)));
    }

    private static AdapterReport.Code classify(RuntimeException failure) {
        String message = failure.getMessage() == null ? "" : failure.getMessage().toLowerCase();
        if (message.contains("window") || message.contains("closed")) {
            return AdapterReport.Code.SURFACE_CLOSED;
        }
        if (message.contains("duplicate") || message.contains("already")) {
            return AdapterReport.Code.DUPLICATE_ID;
        }
        return AdapterReport.Code.HOST_REJECTED;
    }

    // ---------------------------------------------------------------- commands

    /** Registers one Forge command spec into the live command window. */
    public static AdapterReport registerCommand(String name, String description,
            Object handler) {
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

    // --------------------------------------------------------------- registries

    /** Registers an item into the typed item registry. */
    public static AdapterReport registerItem(String namespace, String name, int maxStack) {
        return registerItem(namespace, name, maxStack, null);
    }

    /**
     * Registers an item into the typed item registry, optionally offering the
     * actual live Minecraft item instance constructed by the mod so the host
     * binds that exact object (v26.10-Alpha.5).
     */
    public static AdapterReport registerItem(String namespace, String name, int maxStack,
            Object liveInstance) {
        TypedRegistry<ItemContent> registry = current().items();
        AdapterReport report = registerTyped(registry, namespace, name,
                key -> new ItemContent(key, maxStack));
        if (report.clean() && liveInstance != null && !(liveInstance instanceof String)) {
            AprismRuntime.instance().getGameRegistries()
                    .offerLiveItem(new ResourceKey(namespace, name), liveInstance);
        }
        return report;
    }

    /** Registers a block into the typed block registry. */
    public static AdapterReport registerBlock(String namespace, String name,
            float hardness, float resistance, int luminance) {
        return registerBlock(namespace, name, hardness, resistance, luminance, null);
    }

    /**
     * Registers a block into the typed block registry, optionally offering the
     * actual live Minecraft block instance constructed by the mod so the host
     * binds that exact object (v26.10-Alpha.5).
     */
    public static AdapterReport registerBlock(String namespace, String name,
            float hardness, float resistance, int luminance, Object liveInstance) {
        TypedRegistry<BlockContent> registry = current().blocks();
        AdapterReport report = registerTyped(registry, namespace, name,
                key -> new BlockContent(key, hardness, resistance, luminance));
        if (report.clean() && liveInstance != null && !(liveInstance instanceof String)) {
            AprismRuntime.instance().getGameRegistries()
                    .offerLiveBlock(new ResourceKey(namespace, name), liveInstance);
        }
        return report;
    }

    /** Registers an entity into the typed entity registry. */
    public static AdapterReport registerEntity(String namespace, String name,
            String factoryClass, boolean clientTracked) {
        TypedRegistry<EntityContent> registry = current().entities();
        return registerTyped(registry, namespace, name,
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

    // ---------------------------------------------------------------- payloads

    /** Registers a payload channel and optionally subscribes an inbound listener. */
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

    // ------------------------------------------------------------------- config

    /**
     * Registers and loads a Forge mod config into the extension-local config
     * list. Duplicate file names are refused.
     *
     * @param config the mod config
     * @return accepted/refused report
     */
    public static AdapterReport registerConfig(ModConfig config) {
        if (config == null) {
            return refused("config:null", AdapterReport.Code.HOST_REJECTED,
                    "config is null");
        }
        String id = config.getModId() + ":" + config.getType() + ":"
                + config.getFileName();
        for (ModConfig existing : CONFIGS) {
            String existingKey = existing.getModId() + ":" + existing.getType() + ":"
                    + existing.getFileName();
            if (existingKey.equals(id)) {
                return refused(id, AdapterReport.Code.DUPLICATE_ID,
                        "config already registered: " + id);
            }
        }
        try {
            config.getSpec().attach(config);
            config.loadFromDisk();
            CONFIGS.add(config);
            LOG.info("Forge config registered: " + id + " ("
                    + config.getSpec().getValues().size() + " values)");
            return accepted(id);
        } catch (RuntimeException failure) {
            return refused(id, classify(failure), String.valueOf(failure.getMessage()));
        }
    }

    /** @return registered configs in registration order */
    public static List<ModConfig> registeredConfigs() {
        return List.copyOf(CONFIGS);
    }
}