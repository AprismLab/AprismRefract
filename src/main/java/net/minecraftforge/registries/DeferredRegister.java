package net.minecraftforge.registries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;

import com.aprism.loader.hostinterop.AdapterReport;
import com.aprism.refract.forge.ForgeContentProperties;
import com.aprism.refract.forge.ForgeCoverageBridge;

import net.minecraftforge.eventbus.api.IEventBus;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge DeferredRegister shim (v26.10-Alpha.4).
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
 * <p>Alpha.4 aligns the official binary descriptors for
 * {@code create(IForgeRegistry, String)}, {@code register(String, Supplier)},
 * {@code register(IEventBus)} and {@code getEntries()}. Overloads whose
 * signatures require Minecraft {@code ResourceKey}/ {@code ResourceLocation}/
 * {@code TagKey} types are not present in this cut (pre-26.1 obfuscated
 * runtime lacks those official class names).
 *
 * @param <T> registry value type
 * @author AprismLab@StarsailsClover
 */
public class DeferredRegister<T> {

    private static final Logger LOG = Logger.getLogger(DeferredRegister.class.getName());

    private final IForgeRegistry<T> registry;
    private final String modid;
    private final List<Entry> entries = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(IForgeRegistry<T> registry, String modid) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.modid = Objects.requireNonNull(modid, "modid");
        if (modid.isBlank() || !modid.matches("[a-z0-9][a-z0-9_-]*")) {
            throw new IllegalArgumentException("invalid mod id: " + modid);
        }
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
        RegistryObject<I> object = new RegistryObject<>(modid, name);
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
        bus.addListener(RegisterEvent.class, event -> flush());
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
            AdapterReport report = switch (registry.getRegistryKind()) {
                case "item" -> ForgeCoverageBridge.registerItem(modid, entry.name,
                        ForgeContentProperties.itemMaxStack(value, 64), value);
                case "block" -> {
                    float[] strength = ForgeContentProperties.blockStrength(
                            value, 1.5f, 6.0f);
                    yield ForgeCoverageBridge.registerBlock(modid, entry.name,
                            strength[0], strength[1], 0, value);
                }
                case "entity" -> ForgeCoverageBridge.registerEntity(modid, entry.name,
                        value == null ? "unknown" : value.getClass().getName(), true);
                default -> new AdapterReport(List.of(), List.of(new AdapterReport.Refusal(
                        modid + ":" + entry.name,
                        AdapterReport.Code.CAPABILITY_UNAVAILABLE,
                        "unsupported Forge registry kind: " + registry.getRegistryKind())));
            };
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