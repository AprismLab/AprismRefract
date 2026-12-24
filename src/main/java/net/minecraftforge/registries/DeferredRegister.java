package net.minecraftforge.registries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

import com.aprism.loader.hostinterop.AdapterReport;
import com.aprism.refract.forge.ForgeCoverageBridge;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge DeferredRegister shim (v26.10-Alpha.8).
 *
 * <p>Entries queued with {@link #register(String, Supplier)} are flushed when
 * the {@link RegisterEvent} fires on the bus passed to {@link #register(IEventBus)}.
 * Flushed entries are registered into the live Aprism typed registries through
 * {@link ForgeCoverageBridge}; refusals are logged and leave the
 * {@link RegistryObject} absent. Suppliers are invoked eagerly at flush time
 * (Forge invokes them during registry events as well); the returned value is
 * exposed by {@link RegistryObject#get()} and does not imply the host content
 * binding returned that same object instance.
 *
 * <p>Alpha.8 adds the official MC-typed factory descriptors
 * {@code create(ResourceKey, String)}, {@code createOptional(ResourceKey,
 * String)}, {@code create(ResourceLocation, String)} and
 * {@code createOptional(ResourceLocation, String)} for the supported
 * item/block/entity registry kinds. These shim classes are compiled against
 * compile-only named Minecraft stubs and are remapped together with mods by
 * the Aprism runtime remapper. Other registries map to an unsupported kind and
 * fail closed on flush.
 *
 * @param <T> registry value type
 * @author AprismLab@StarsailsClover
 */
public class DeferredRegister<T> {

    private static final Logger LOG = Logger.getLogger(DeferredRegister.class.getName());

    private final String registryKind;
    private final String modid;
    private final List<Entry> entries = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(String registryKind, String modid) {
        this.registryKind = Objects.requireNonNull(registryKind, "registryKind");
        this.modid = Objects.requireNonNull(modid, "modid");
        if (modid.isBlank() || !modid.matches("[a-z0-9][a-z0-9_-]*")) {
            throw new IllegalArgumentException("invalid mod id: " + modid);
        }
    }

    private DeferredRegister(IForgeRegistry<T> registry, String modid) {
        this(Objects.requireNonNull(registry, "registry").getRegistryKind(), modid);
    }

    /**
     * Creates a deferred register for a Forge registry constant.
     *
     * @param registry the target Forge registry
     * @param modid    the owning mod id / content namespace
     * @param <T>      value type
     * @return the deferred register
     */
    public static <T> DeferredRegister<T> create(IForgeRegistry<T> registry,
            String modid) {
        return new DeferredRegister<>(registry, modid);
    }

    /**
     * Creates a deferred register from an official {@code ResourceKey}.
     * Supported item/block/entity keys map to the host typed registries; other
     * registry keys create a fail-closed handle whose flush refuses entries.
     *
     * @param registryKey target registry key
     * @param modid       owning mod id / content namespace
     * @param <B>         value type
     * @return the deferred register
     */
    public static <B> DeferredRegister<B> create(
            ResourceKey<? extends Registry<B>> registryKey, String modid) {
        Objects.requireNonNull(registryKey, "registryKey");
        @SuppressWarnings("unchecked")
        ResourceKey<? extends Registry<?>> key =
                (ResourceKey<? extends Registry<?>>) (ResourceKey<?>) registryKey;
        return new DeferredRegister<>(RegistryKindSupport.kindFor(key), modid);
    }

    /**
     * Official optional-registry factory. Known item/block/entity registries
     * behave like {@link #create(ResourceKey, String)}; unknown/optional
     * registries remain fail-closed at flush time.
     *
     * @param registryKey target registry key
     * @param modid       owning mod id
     * @param <B>         value type
     * @return the deferred register
     */
    public static <B> DeferredRegister<B> createOptional(
            ResourceKey<? extends Registry<B>> registryKey, String modid) {
        return create(registryKey, modid);
    }

    /**
     * Creates a deferred register from a registry id (for example
     * {@code minecraft:item}).
     *
     * @param registryId target registry id
     * @param modid      owning mod id
     * @param <B>        value type
     * @return the deferred register
     */
    public static <B> DeferredRegister<B> create(ResourceLocation registryId,
            String modid) {
        Objects.requireNonNull(registryId, "registryId");
        return new DeferredRegister<>(RegistryKindSupport.kindFor(registryId), modid);
    }

    /**
     * Official optional-registry factory from a registry id.
     *
     * @param registryId target registry id
     * @param modid      owning mod id
     * @param <B>        value type
     * @return the deferred register
     */
    public static <B> DeferredRegister<B> createOptional(ResourceLocation registryId,
            String modid) {
        return create(registryId, modid);
    }

    /**
     * Queues one registry entry.
     *
     * @param name entry path
     * @param sup  value supplier invoked when the register event fires
     * @param <I>  entry type
     * @return the registry object handle
     */
    public <I extends T> RegistryObject<I> register(String name,
            Supplier<? extends I> sup) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(sup, "sup");
        if (registered) {
            throw new IllegalStateException(
                    "Cannot add entries after DeferredRegister.register(IEventBus)");
        }
        if (!name.matches("[a-z0-9][a-z0-9_/-]*")) {
            throw new IllegalArgumentException("invalid entry name: " + name);
        }
        RegistryObject<I> object = new RegistryObject<>(modid, name, registryKind);
        @SuppressWarnings("unchecked")
        RegistryObject<Object> erased = (RegistryObject<Object>) (RegistryObject<?>) object;
        entries.add(new Entry(name, erased, sup));
        return object;
    }

    /**
     * Subscribes this deferred register to the RegisterEvent on the given bus.
     *
     * @param bus the mod-scoped event bus
     */
    public void register(IEventBus bus) {
        Objects.requireNonNull(bus, "bus");
        if (registered) {
            return;
        }
        registered = true;
        bus.addListener(RegisterEvent.class, event -> {
            if (matches(event)) {
                flush();
            }
        });
    }

    private boolean matches(RegisterEvent event) {
        ResourceKey<?> expected = RegistryKindSupport.keyForKind(registryKind);
        return expected != null && expected.equals(event.getRegistryKey());
    }

    /**
     * Returns the queued registry objects in registration order. Matches the
     * official {@code getEntries()Ljava/util/Collection;} descriptor.
     *
     * @return immutable snapshot of the registered objects
     */
    public Collection<RegistryObject<T>> getEntries() {
        List<RegistryObject<T>> view = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            @SuppressWarnings("unchecked")
            RegistryObject<T> typed = (RegistryObject<T>) (RegistryObject<?>) entry.object;
            view.add(typed);
        }
        return Collections.unmodifiableList(view);
    }

    private void flush() {
        for (Entry entry : entries) {
            Object value;
            try {
                value = entry.supplier.get();
            } catch (RuntimeException failure) {
                LOG.warning("DeferredRegister " + modid + ":" + entry.name
                        + " supplier threw during RegisterEvent: " + failure);
                continue;
            }
            AdapterReport report = RegistryKindSupport.register(
                    registryKind, modid, entry.name, value);
            if (report.clean()) {
                entry.object.markPresent(value);
            } else {
                LOG.warning("DeferredRegister " + modid + ":" + entry.name
                        + " refused: " + report.refusals());
            }
        }
    }

    private final class Entry {
        final String name;
        final RegistryObject<Object> object;
        final Supplier<?> supplier;

        Entry(String name, RegistryObject<Object> object, Supplier<?> supplier) {
            this.name = name;
            this.object = object;
            this.supplier = supplier;
        }
    }
}