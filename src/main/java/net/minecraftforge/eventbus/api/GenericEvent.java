package net.minecraftforge.eventbus.api;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.3): generic event base matching Forge
 * EventBus 6's binary shape.
 *
 * @param <T> the generic event payload type
 * @author AprismLab@StarsailsClover
 */
public class GenericEvent<T> extends Event {

    private final Class<T> genericType;

    public GenericEvent() {
        this(null);
    }

    protected GenericEvent(Class<T> genericType) {
        this.genericType = genericType;
    }

    /**
     * @return the payload type of this generic event
     */
    public java.lang.reflect.Type getGenericType() {
        return genericType;
    }
}