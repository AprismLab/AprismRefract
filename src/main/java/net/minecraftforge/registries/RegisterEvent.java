package net.minecraftforge.registries;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.IModBusEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge register-event shim (v26.10-Alpha.8). Posted on the mod event bus
 * after mod construction and before common setup; DeferredRegister flushes on
 * this event, mirroring Forge's registry-window ordering. Implements
 * {@link IModBusEvent} to match the official class hierarchy marker.
 *
 * <p>Alpha.8 adds the official MC-typed direct registration descriptors
 * {@code register(ResourceKey, ResourceLocation, Supplier<T>)} and
 * {@code register(ResourceKey, Consumer<RegisterHelper<T>>)} plus the
 * {@link RegisterHelper} interface, compiled against compile-only named
 * Minecraft stubs and remapped at runtime. Direct registrations are limited
 * to item/block/entity registries; other keys fail closed. The event-level
 * registry-key/registry getter surface remains unsupported in this cut.
 *
 * @author AprismLab@StarsailsClover
 */
public class RegisterEvent extends Event implements IModBusEvent {

    public RegisterEvent() {
        setCancelable(false);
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
     * {@code register(ResourceKey, ResourceLocation, Supplier<T>)}.
     *
     * @param registryKey target registry key
     * @param id          entry id
     * @param supplier    value supplier
     * @param <T>         value type
     */
    public <T> void register(ResourceKey<? extends Registry<T>> registryKey,
            ResourceLocation id, Supplier<T> supplier) {
        Objects.requireNonNull(registryKey, "registryKey");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(supplier, "supplier");
        String kind = kindFor(registryKey);
        RegistryKindSupport.registerOrThrow(kind, id.getNamespace(), id.getPath(),
                supplier.get());
    }

    /**
     * Official descriptor
     * {@code register(ResourceKey, Consumer<RegisterHelper<T>>)}.
     *
     * @param registryKey target registry key
     * @param consumer    registration callback
     * @param <T>         value type
     */
    public <T> void register(ResourceKey<? extends Registry<T>> registryKey,
            Consumer<RegisterHelper<T>> consumer) {
        Objects.requireNonNull(registryKey, "registryKey");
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