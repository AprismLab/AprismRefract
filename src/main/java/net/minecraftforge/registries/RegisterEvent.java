package net.minecraftforge.registries;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge register-event shim (v26.10-Alpha.4). Posted on the mod event bus
 * after mod construction and before common setup; DeferredRegister flushes on
 * this event, mirroring Forge's registry-window ordering. Implements
 * {@link IModBusEvent} to match the official class hierarchy marker.
 *
 * @author AprismLab@StarsailsClover
 */
public class RegisterEvent extends Event implements IModBusEvent {

    public RegisterEvent() {
        setCancelable(false);
    }
}