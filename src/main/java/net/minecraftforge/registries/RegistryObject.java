package net.minecraftforge.registries;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge deferred registry object shim (v26.10-Alpha.4).
 *
 * <p>{@link #isPresent()} flips true only after the owning
 * {@link DeferredRegister} flushes and the Aprism host accepted the entry;
 * {@link #get()} throws before that, matching Forge's unloaded registry-object
 * guard. The official 1.21.4 no-MC-typed methods ({@code orElse},
 * {@code orElseGet}, {@code orElseThrow}, {@code stream}, {@code ifPresent},
 * {@code filter}, {@code map}, {@code flatMap}, {@code lazyMap},
 * {@code equals}/{@code hashCode}) are exposed with official descriptors so
 * official-compiled binaries can use them. Methods whose descriptors require
 * pre-26.1 obfuscated Minecraft types ({@code getId}, {@code getKey},
 * {@code getHolder}) are intentionally not claimed in this cut.
 *
 * @param <T> the value type
 * @author AprismLab@StarsailsClover
 */
public final class RegistryObject<T> implements Supplier<T> {

    private final String namespace;
    private final String name;
    private volatile boolean present;
    private volatile T value;

    RegistryObject(String namespace, String name) {
        this.namespace = namespace;
        this.name = name;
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
            return new RegistryObject<>(namespace, name);
        }
        return this;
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