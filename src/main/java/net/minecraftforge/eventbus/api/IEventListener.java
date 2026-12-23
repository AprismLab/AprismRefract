package net.minecraftforge.eventbus.api;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.3): event listener callback shape used by
 * {@link IEventBusInvokeDispatcher}.
 *
 * @author AprismLab@StarsailsClover
 */
public interface IEventListener {

    void invoke(Event event);

    default String listenerName() {
        return getClass().getName();
    }
}