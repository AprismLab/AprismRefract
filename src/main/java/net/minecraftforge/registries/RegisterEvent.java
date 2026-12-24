package net.minecraftforge.registries;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.IModBusEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge register-event shim (v26.10-Alpha.8, per-registry stream in
 * Alpha.10). Posted on the mod event bus once per supported registry (item,
 * block, entity_type) after mod construction and before common setup;
 * {@link DeferredRegister} flushes only when the event's registry key matches
 * its kind, mirroring Forge's registry-window ordering. Implements
 * {@link IModBusEvent} to match the official class hierarchy marker.
 *
 * <p>Alpha.8 added the official MC-typed direct registration descriptors
 * {@code register(ResourceKey, ResourceLocation, Supplier<T>)} and
 * {@code register(ResourceKey, Consumer<RegisterHelper<T>>)} plus the
 * {@link RegisterHelper} interface, compiled against compile-only named
 * Minecraft stubs and remapped at runtime. Alpha.10 adds the official event
 * getters {@code getRegistryKey()}, {@code getForgeRegistry()} and
 * {@code getVanillaRegistry()}; the vanilla registry comes from the live
 * {@code BuiltInRegistries} fields via the named stubs. As in official Forge,
 * direct registration silently no-ops when the requested registry key does not
 * equal the event's registry key. Direct registrations remain limited to
 * item/block/entity registries; other keys fail closed.
 *
 * @author AprismLab@StarsailsClover
 */
public class RegisterEvent extends Event implements IModBusEvent {

    private final ResourceKey<? extends Registry<?>> registryKey;
    private final IForgeRegistry<?> forgeRegistry;
    private final Registry<?> vanillaRegistry;

    /**
     * Creates a registry-scoped register event.
     *
     * @param registryKey    target registry key
     * @param forgeRegistry  Forge registry handle (may be null for unsupported)
     * @param vanillaRegistry live vanilla Minecraft registry (may be null in
     *                        compile-stub unit tests)
     */
    public RegisterEvent(ResourceKey<? extends Registry<?>> registryKey,
            IForgeRegistry<?> forgeRegistry, Registry<?> vanillaRegistry) {
        this.registryKey = Objects.requireNonNull(registryKey, "registryKey");
        this.forgeRegistry = forgeRegistry;
        this.vanillaRegistry = vanillaRegistry;
        setCancelable(false);
    }

    /**
     * Creates the event for a supported registry key, resolving its Forge
     * registry handle and live vanilla registry from compile-only named stubs.
     *
     * @param registryKey target registry key
     * @return the register event
     */
    public static RegisterEvent forRegistry(
            ResourceKey<? extends Registry<?>> registryKey) {
        Objects.requireNonNull(registryKey, "registryKey");
        String kind = RegistryKindSupport.kindFor(registryKey);
        return new RegisterEvent(registryKey,
                RegistryKindSupport.forgeRegistryForKind(kind),
                RegistryKindSupport.vanillaRegistryForKind(kind));
    }

    /**
     * Posts one RegisterEvent for each supported registry in deterministic
     * order: item, block, entity_type.
     *
     * @param bus the mod event bus
     */
    public static void postForSupportedRegistries(IEventBus bus) {
        Objects.requireNonNull(bus, "bus");
        for (ResourceKey<? extends Registry<?>> key
                : RegistryKindSupport.supportedKeys()) {
            bus.post(forRegistry(key));
        }
    }

    /**
     * Official registry key for this event.
     *
     * @return the registry key this event targets
     */
    public ResourceKey<? extends Registry<?>> getRegistryKey() {
        return registryKey;
    }

    /**
     * Official Forge registry handle getter. Returns the shared
     * {@code ForgeRegistries} handle for item/block/entity events.
     *
     * @param <T> registry value type
     * @return the Forge registry handle
     */
    @SuppressWarnings("unchecked")
    public <T> IForgeRegistry<T> getForgeRegistry() {
        return (IForgeRegistry<T>) forgeRegistry;
    }

    /**
     * Official vanilla registry getter. On live targets this is the actual
     * Minecraft {@code BuiltInRegistries} object; compile-stub unit tests may
     * see null unless a registry was injected through the constructor.
     *
     * @param <T> registry value type
     * @return the vanilla Minecraft registry
     */
    @SuppressWarnings("unchecked")
    public <T> Registry<T> getVanillaRegistry() {
        return (Registry<T>) vanillaRegistry;
    }

    @Override
    public String toString() {
        return "RegisterEvent";
    }

    /**
     * Official direct-registration helper handed to
     * {@link #register(ResourceKey, Consumer)} listeners.
     *
     * @param <T> registry value type
     */
    public interface RegisterHelper<T> {

        /**
         * Registers a value in the active mod namespace (official default
         * method; requires an active {@link ModLoadingContext}).
         *
         * @param name  entry path in the active mod namespace
         * @param value entry value
         */
        default void register(String name, T value) {
            Objects.requireNonNull(name, "name");
            String modId = ModLoadingContext.get().getActiveContainer().getModId();
            ResourceLocation id = ResourceLocation.tryParse(modId + ":" + name);
            if (id == null) {
                throw new IllegalArgumentException("invalid registry id: "
                        + modId + ":" + name);
            }
            register(id, value);
        }

        /**
         * Official default method registering at a key location.
         *
         * @param key   entry resource key
         * @param value entry value
         */
        default void register(ResourceKey<T> key, T value) {
            Objects.requireNonNull(key, "key");
            register(key.location(), value);
        }

        /**
         * Registers a value at an explicit resource location.
         *
         * @param id    namespaced entry id
         * @param value entry value
         */
        void register(ResourceLocation id, T value);
    }

    /**
     * Official descriptor
     * {@code register(ResourceKey, ResourceLocation, Supplier<T>)}. Silently
     * ignores calls whose registry key differs from this event's key, matching
     * official Forge semantics.
     *
     * @param registryKey target registry key
     * @param id          entry id
     * @param supplier    value supplier
     * @param <T>         value type
     */
    public <T> void register(ResourceKey<? extends Registry<T>> registryKey,
            ResourceLocation id, Supplier<T> supplier) {
        if (!this.registryKey.equals(registryKey)) {
            return;
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(supplier, "supplier");
        String kind = kindFor(registryKey);
        RegistryKindSupport.registerOrThrow(kind, id.getNamespace(), id.getPath(),
                supplier.get());
    }

    /**
     * Official descriptor
     * {@code register(ResourceKey, Consumer<RegisterHelper<T>>)}. Silently
     * ignores calls whose registry key differs from this event's key.
     *
     * @param registryKey target registry key
     * @param consumer    registration callback
     * @param <T>         value type
     */
    public <T> void register(ResourceKey<? extends Registry<T>> registryKey,
            Consumer<RegisterHelper<T>> consumer) {
        if (!this.registryKey.equals(registryKey)) {
            return;
        }
        Objects.requireNonNull(consumer, "consumer");
        String kind = kindFor(registryKey);
        consumer.accept(new RegisterHelper<T>() {
            @Override
            public void register(ResourceLocation id, T value) {
                Objects.requireNonNull(id, "id");
                RegistryKindSupport.registerOrThrow(kind, id.getNamespace(),
                        id.getPath(), value);
            }
        });
    }

    private static <T> String kindFor(ResourceKey<? extends Registry<T>> key) {
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<?>> raw =
                (ResourceKey<? extends Registry<?>>) (ResourceKey<?>) key;
        return RegistryKindSupport.kindFor(raw);
    }
}