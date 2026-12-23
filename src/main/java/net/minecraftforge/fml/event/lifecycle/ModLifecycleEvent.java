package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.IModBusEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge API shim (v26.10-Alpha.3): base class of lifecycle events, aligned
 * with Forge 1.21.4's official hierarchy.
 *
 * @author AprismLab@StarsailsClover
 */
public class ModLifecycleEvent extends Event implements IModBusEvent {

    private final ModContainer container;

    public ModLifecycleEvent(ModContainer container) {
        this.container = container;
    }

    public final String description() {
        return getClass().getSimpleName() + ": "
                + (container == null ? "unknown" : container.getModId());
    }

    ModContainer getContainer() {
        return container;
    }
}