package net.minecraftforge.eventbus.api;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.3): dispatch wrapper supplied by callers of
 * {@code IEventBus.post(Event, IEventBusInvokeDispatcher)}.
 *
 * @author AprismLab@StarsailsClover
 */
public interface IEventBusInvokeDispatcher {

    void invoke(IEventListener listener, Event event);
}