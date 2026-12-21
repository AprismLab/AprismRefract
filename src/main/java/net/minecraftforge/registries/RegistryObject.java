package net.minecraftforge.registries;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge deferred registry object shim (v26.10-Alpha.2). {@link #isPresent()}
 * flips true only after the owning {@link DeferredRegister} flushes and the
 * Aprism host accepted the entry; {@link #get()} throws before that, matching
 * Forge's unloaded registry-object guard.
 *
 * @param <T> the value type
 * @author AprismLab@StarsailsClover
 */
public class RegistryObject<T> {

    private final String namespace;
    private final String name;
    private volatile boolean present;
    private volatile T value;

    RegistryObject(String namespace, String name) {
        this.namespace = namespace;
        this.name = name;
    }

    public boolean isPresent() {
        return present;
    }

    public T get() {
        if (!present) {
            throw new NullPointerException(
                    "Registry object not present: " + namespace + ":" + name);
        }
        return value;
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