package net.minecraftforge.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge config spec shim (v26.10-Alpha.2).
 *
 * <p>Implements the value-tree declaration surface used by Forge mods:
 * {@code Builder.define/defineInRange/push/pop/build}, typed
 * {@code ConfigValue} handles, value get/set/save and loaded-state gating.
 * Persistence uses a simplified flat {@code path=value} file through
 * {@link ModConfig}; full Forge TOML comments, config GUIs and network sync
 * are not implemented.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ForgeConfigSpec implements IConfigSpec<ForgeConfigSpec> {

    private final List<ConfigValue<?>> values;
    private volatile ModConfig config;

    private ForgeConfigSpec(List<ConfigValue<?>> values) {
        this.values = List.copyOf(values);
        for (ConfigValue<?> value : this.values) {
            value.attachSpec(this);
        }
    }

    /**
     * @return whether a mod config has been attached (loaded)
     */
    public boolean isLoaded() {
        return config != null;
    }

    /**
     * @return the attached mod config, or null when not loaded
     */
    public ModConfig getConfig() {
        return config;
    }

    /**
     * @return all declared values in declaration order
     */
    public List<ConfigValue<?>> getValues() {
        return values;
    }

    /**
     * Attaches a mod config and marks the spec loaded.
     *
     * @param modConfig the owning config
     */
    public void attach(ModConfig modConfig) {
        this.config = Objects.requireNonNull(modConfig, "modConfig");
    }

    /**
     * Persists current values through the attached {@link ModConfig}.
     */
    public void save() {
        ModConfig current = config;
        if (current == null) {
            throw new IllegalStateException("Config spec is not loaded");
        }
        current.writeToDisk();
    }

    /**
     * Applies a persisted key/value when the key matches a declared value.
     *
     * @param path flat value path
     * @param raw  persisted raw value
     */
    public void applyLoaded(String path, String raw) {
        for (ConfigValue<?> value : values) {
            if (value.getPath().equals(path)) {
                value.applyLoaded(raw);
                return;
            }
        }
    }

    /**
     * Base type for declaring config values in a {@link Builder}.
     */
    public static final class Builder {
        private final List<String> pendingComments = new ArrayList<>();
        private final List<String> path = new ArrayList<>();
        private final Map<String, ConfigValue<?>> values = new LinkedHashMap<>();

        public Builder comment(String comment) {
            pendingComments.clear();
            if (comment != null) {
                pendingComments.add(comment);
            }
            return this;
        }

        public Builder comment(String... comments) {
            pendingComments.clear();
            if (comments != null) {
                for (String comment : comments) {
                    if (comment != null) {
                        pendingComments.add(comment);
                    }
                }
            }
            return this;
        }

        public Builder translation(String translation) {
            return this;
        }

        public Builder push(String section) {
            Objects.requireNonNull(section, "section");
            path.add(section);
            return this;
        }

        public Builder pop() {
            if (!path.isEmpty()) {
                path.remove(path.size() - 1);
            }
            return this;
        }

        public BooleanValue define(String name, boolean defaultValue) {
            String full = reserve(name);
            BooleanValue value = new BooleanValue(full, defaultValue, v -> true);
            values.put(full, value);
            return value;
        }

        public IntValue defineInRange(String name, int defaultValue, int min, int max) {
            if (min > max) {
                throw new IllegalArgumentException("min > max");
            }
            if (defaultValue < min || defaultValue > max) {
                throw new IllegalArgumentException("default value out of range");
            }
            String full = reserve(name);
            IntValue value = new IntValue(full, defaultValue,
                    v -> v >= min && v <= max);
            values.put(full, value);
            return value;
        }

        public DoubleValue defineInRange(String name, double defaultValue,
                double min, double max) {
            if (min > max) {
                throw new IllegalArgumentException("min > max");
            }
            if (defaultValue < min || defaultValue > max) {
                throw new IllegalArgumentException("default value out of range");
            }
            String full = reserve(name);
            DoubleValue value = new DoubleValue(full, defaultValue,
                    v -> v >= min && v <= max);
            values.put(full, value);
            return value;
        }

        public ConfigValue<String> define(String name, String defaultValue) {
            Objects.requireNonNull(defaultValue, "defaultValue");
            String full = reserve(name);
            ConfigValue<String> value = new ConfigValue<>(full, String.class,
                    defaultValue, v -> true);
            values.put(full, value);
            return value;
        }

        private String reserve(String name) {
            Objects.requireNonNull(name, "name");
            String full = path.isEmpty() ? name : String.join(".", path) + "." + name;
            if (values.containsKey(full)) {
                throw new IllegalArgumentException("duplicate config value: " + full);
            }
            pendingComments.clear();
            return full;
        }

        public ForgeConfigSpec build() {
            return new ForgeConfigSpec(new ArrayList<>(values.values()));
        }
    }

    /**
     * A typed config value handle.
     *
     * @param <T> the value type
     */
    public static class ConfigValue<T> implements Supplier<T> {
        private final String path;
        private final Class<T> type;
        private final T defaultValue;
        private final Predicate<T> validator;
        private volatile T value;
        private volatile ForgeConfigSpec spec;

        ConfigValue(String path, Class<T> type, T defaultValue, Predicate<T> validator) {
            this.path = path;
            this.type = type;
            this.defaultValue = defaultValue;
            this.value = defaultValue;
            this.validator = validator;
        }

        void attachSpec(ForgeConfigSpec spec) {
            this.spec = spec;
        }

        private void ensureLoaded() {
            ForgeConfigSpec current = spec;
            if (current == null || !current.isLoaded()) {
                throw new IllegalStateException(
                        "Cannot access config value before config is loaded: " + path);
            }
        }

        public String getPath() {
            return path;
        }

        public T getDefault() {
            return defaultValue;
        }

        @Override
        public T get() {
            ensureLoaded();
            return value;
        }

        public void set(T newValue) {
            ensureLoaded();
            Objects.requireNonNull(newValue, "value");
            if (!type.isInstance(newValue)) {
                throw new IllegalArgumentException("expected " + type.getSimpleName());
            }
            if (!validator.test(newValue)) {
                throw new IllegalArgumentException("value rejected by validator: " + newValue);
            }
            this.value = newValue;
        }

        public void save() {
            ensureLoaded();
            spec.save();
        }

        public String serializeValue() {
            return String.valueOf(value);
        }

        @SuppressWarnings("unchecked")
        void applyLoaded(String raw) {
            try {
                Object parsed = switch (type.getSimpleName()) {
                    case "Boolean" -> Boolean.parseBoolean(raw.trim());
                    case "Integer" -> Integer.parseInt(raw.trim());
                    case "Double" -> Double.parseDouble(raw.trim());
                    case "String" -> raw;
                    default -> throw new IllegalArgumentException("unsupported type " + type);
                };
                setRawValidated((T) parsed);
            } catch (RuntimeException invalid) {
                // Invalid persisted values fall back to the default, fail-safe.
                this.value = defaultValue;
            }
        }

        private void setRawValidated(T candidate) {
            if (!validator.test(candidate)) {
                this.value = defaultValue;
            } else {
                this.value = candidate;
            }
        }
    }

    /** Boolean config value handle. */
    public static class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(String path, boolean defaultValue, Predicate<Boolean> validator) {
            super(path, Boolean.class, defaultValue, validator);
        }
    }

    /** Integer config value handle. */
    public static class IntValue extends ConfigValue<Integer> {
        IntValue(String path, int defaultValue, Predicate<Integer> validator) {
            super(path, Integer.class, defaultValue, validator);
        }
    }

    /** Double config value handle. */
    public static class DoubleValue extends ConfigValue<Double> {
        DoubleValue(String path, double defaultValue, Predicate<Double> validator) {
            super(path, Double.class, defaultValue, validator);
        }
    }
}