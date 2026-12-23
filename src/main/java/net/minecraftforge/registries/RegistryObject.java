package net.minecraftforge.registries;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge deferred registry object shim (v26.10-Alpha.8).
 *
 * <p>{@link #isPresent()} flips true only after the owning
 * {@link DeferredRegister} flushes and the Aprism host accepted the entry;
 * {@link #get()} throws before that, matching Forge's unloaded registry-object
 * guard. The official no-MC-typed methods ({@code orElse}, {@code orElseGet},
 * {@code orElseThrow}, {@code stream}, {@code ifPresent}, {@code filter},
 * {@code map}, {@code flatMap}, {@code lazyMap}, {@code equals}/{@code hashCode})
 * are exposed with official descriptors. Alpha.8 adds official
 * {@link #getId()} and {@link #getKey()} for registry objects whose registry
 * kind is one of item/block/entity; {@code getHolder()} remains unsupported.
 *
 * @param <T> the value type
 * @author AprismLab@StarsailsClover
 */
public final class RegistryObject<T> implements Supplier<T> {

    private final String namespace;
    private final String name;
    private final String registryKind;
    private volatile boolean present;
    private volatile T value;

    RegistryObject(String namespace, String name) {
        this(namespace, name, null);
    }

    RegistryObject(String namespace, String name, String registryKind) {
        this.namespace = namespace;
        this.name = name;
        this.registryKind = registryKind;
    }

    @Override
    public T get() {
        if (!present) {
            throw new NullPointerException(
                    "Registry object not present: " + namespace + ":" + name);
        }
        return value;
    }

    public boolean isPresent() {
        return present;
    }

    public void ifPresent(Consumer<? super T> consumer) {
        if (present) {
            consumer.accept(value);
        }
    }

    public RegistryObject<T> filter(Predicate<? super T> predicate) {
        if (present && !predicate.test(value)) {
            return new RegistryObject<>(namespace, name, registryKind);
        }
        return this;
    }

    /**
     * Official {@code getId()} descriptor. Returns the declared registry id
     * even before the entry is present, matching Forge's registry object
     * identity semantics.
     *
     * @return the namespaced registry id
     */
    public ResourceLocation getId() {
        ResourceLocation id = ResourceLocation.tryParse(namespace + ":" + name);
        if (id == null) {
            throw new IllegalStateException("Invalid registry id: "
                    + namespace + ":" + name);
        }
        return id;
    }

    /**
     * Official {@code getKey()} descriptor for item/block/entity registry
     * objects. Fails closed for unsupported registry kinds.
     *
     * @return the registry key for this entry
     */
    @SuppressWarnings("unchecked")
    public ResourceKey<T> getKey() {
        ResourceKey<?> raw = RegistryKindSupport.keyForKind(registryKind);
        if (raw == null) {
            throw new IllegalStateException(
                    "No registry key available for registry kind: " + registryKind);
        }
        ResourceKey<? extends Registry<T>> key =
                (ResourceKey<? extends Registry<T>>) (ResourceKey<?>) raw;
        return ResourceKey.create(key, getId());
    }

    public <U> Optional<U> map(Function<? super T, ? extends U> mapper) {
        return present ? Optional.ofNullable(mapper.apply(value)) : Optional.empty();
    }

    public <U> Optional<U> flatMap(
            Function<? super T, ? extends Optional<U>> mapper) {
        return present ? mapper.apply(value) : Optional.empty();
    }

    public <U> Supplier<U> lazyMap(Function<? super T, ? extends U> mapper) {
        return () -> present ? mapper.apply(value) : null;
    }

    public T orElse(T other) {
        return present ? value : other;
    }

    public T orElseGet(Supplier<? extends T> other) {
        return present ? value : other.get();
    }

    public <X extends Throwable> T orElseThrow(Supplier<? extends X> exceptionSupplier)
            throws X {
        if (present) {
            return value;
        }
        throw exceptionSupplier.get();
    }

    public Stream<T> stream() {
        return present ? Stream.of(value) : Stream.empty();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof RegistryObject<?> other)) {
            return false;
        }
        return namespace.equals(other.namespace) && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, name);
    }

    @Override
    public String toString() {
        return "RegistryObject[" + namespace + ":" + name
                + (present ? "" : ", not present") + "]";
    }

    void markPresent(T value) {
        this.value = value;
        this.present = true;
    }

    String namespace() {
        return namespace;
    }

    String path() {
        return name;
    }
}