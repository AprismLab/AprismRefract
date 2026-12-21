package net.minecraftforge.event;

import java.util.Objects;

import com.aprism.loader.hostinterop.AdapterReport;
import com.aprism.refract.forge.ForgeCoverageBridge;

import net.minecraftforge.eventbus.api.Event;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge command-registration event shim (v26.10-Alpha.2).
 *
 * <p>Forge mods normally register Brigadier literal/argument nodes on
 * {@code getDispatcher()}. This shim does not implement Brigadier's command
 * tree; it exposes the Aprism bridge helper {@link #register(String, String, Object)}
 * which forwards a command spec into the host {@code CommandRegistration}
 * window. That registration is real at the loader level, while world-join
 * Brigadier binding remains unproven and is documented as a boundary.
 *
 * @author AprismLab@StarsailsClover
 */
public class RegisterCommandsEvent extends Event {

    public RegisterCommandsEvent() {
        setCancelable(false);
    }

    /**
     * Registers a command spec through the Forge coverage bridge.
     *
     * @param name        command name
     * @param description description
     * @param handler     execution handler object
     * @return accepted/refused report
     */
    public AdapterReport register(String name, String description, Object handler) {
        return ForgeCoverageBridge.registerCommand(
                Objects.requireNonNull(name, "name"), description, handler);
    }

    /**
     * Registers a command with an empty description.
     *
     * @param name    command name
     * @param handler execution handler object
     * @return accepted/refused report
     */
    public AdapterReport register(String name, Object handler) {
        return register(name, "", handler);
    }
}