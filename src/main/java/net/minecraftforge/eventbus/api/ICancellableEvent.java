package net.minecraftforge.eventbus.api;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: cancellation contract used by modern Forge/EventBus 6
 * events (v26.10-Alpha.2). {@link Event} implements it as well so both the
 * classic and modern cancellation styles resolve to the same bus check.
 *
 * @author AprismLab@StarsailsClover
 */
public interface ICancellableEvent {

    /**
     * @return whether the event has been canceled
     */
    boolean isCanceled();

    /**
     * Cancels or un-cancels the event.
     *
     * @param canceled the new cancellation state
     */
    void setCanceled(boolean canceled);
}