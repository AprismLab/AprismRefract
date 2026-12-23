package net.minecraftforge.eventbus.api;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim: base class for Forge events (v26.10-Alpha.2).
 *
 * <p>Carries the classic Forge cancellation and result surface. Events are
 * not cancelable by default; a cancelable event subclass calls
 * {@link #setCancelable(boolean)} in its constructor, matching the Forge
 * 1.20-and-earlier convention. Modern Forge events may instead implement
 * {@link ICancellableEvent} directly; the bus checks that interface too.
 *
 * @author AprismLab@StarsailsClover
 */
public class Event implements ICancellableEvent {

    /** Result values used by Forge result-bearing events. */
    public enum Result {
        DENY,
        DEFAULT,
        ALLOW
    }

    private boolean cancelable;
    private boolean canceled;
    private Result result = Result.DEFAULT;
    private boolean hasResult;
    private EventPriority phase;

    /**
     * Marks whether this event can be canceled.
     *
     * @param cancelable true to allow cancellation
     */
    protected void setCancelable(boolean cancelable) {
        this.cancelable = cancelable;
    }

    /**
     * @return whether this event can be canceled
     */
    public boolean isCancelable() {
        return cancelable;
    }

    @Override
    public boolean isCanceled() {
        return canceled;
    }

    @Override
    public void setCanceled(boolean canceled) {
        if (canceled && !cancelable) {
            throw new UnsupportedOperationException(
                    "Attempted to cancel uncancelable event " + getClass().getName());
        }
        this.canceled = canceled;
    }

    /**
     * @return whether this event carries a result
     */
    public boolean hasResult() {
        return hasResult;
    }

    /**
     * Marks this event as result-bearing.
     */
    protected void setHasResult() {
        this.hasResult = true;
    }

    /**
     * @return the current result
     */
    public Result getResult() {
        return result;
    }

    /**
     * Sets the event result.
     *
     * @param result the new result
     */
    public void setResult(Result result) {
        this.result = result == null ? Result.DEFAULT : result;
    }

    /**
     * Cancels this event (same as {@code setCanceled(true)}).
     */
    public void cancel() {
        setCanceled(true);
    }

    /**
     * Returns the Forge dispatch phase of this event. The bus sets it to the
     * priority of the listener currently being invoked.
     *
     * @return current dispatch phase, or null before dispatch started
     */
    public EventPriority getPhase() {
        return phase;
    }

    /**
     * Sets the Forge dispatch phase (priority) of this event.
     *
     * @param phase new dispatch phase
     */
    public void setPhase(EventPriority phase) {
        this.phase = phase;
    }
}