package net.minecraftforge.fml.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import net.minecraftforge.common.ForgeConfigSpec;

//GitHub@AprismLab | AprismLab@StarsailsClover
/**
 * Forge mod config shim (v26.10-Alpha.2). Carries type, file name and spec,
 * and persists values as a flat {@code path=value} properties-style file in
 * {@code config/} (overridable via {@code -Daprism.configDir=...}).
 *
 * <p>Boundary: this is not Forge's full TOML parser, comment-preserving
 * writer, config GUI or network sync.
 *
 * @author AprismLab@StarsailsClover
 */
public final class ModConfig {

    /** Forge config types used by mods. */
    public enum Type {
        COMMON,
        CLIENT,
        SERVER;

        /**
         * Matches the official Forge {@code ModConfig.Type.extension()}
         * descriptor; Forge configs use the TOML extension even though this
         * shim persists a flat key/value representation.
         *
         * @return the config file extension without dot
         */
        public String extension() {
            return "toml";
        }
    }

    private final String modId;
    private final Type type;
    private final String fileName;
    private final ForgeConfigSpec spec;

    public ModConfig(String modId, Type type, String fileName, ForgeConfigSpec spec) {
        this.modId = modId == null ? "unknown" : modId;
        this.type = Objects.requireNonNull(type, "type");
        this.fileName = normalizeFileName(modId, type, fileName);
        this.spec = Objects.requireNonNull(spec, "spec");
    }

    private static String normalizeFileName(String modId, Type type, String fileName) {
        if (fileName != null && !fileName.isBlank()) {
            return fileName.endsWith(".toml") ? fileName : fileName + ".toml";
        }
        String id = modId == null || modId.isBlank() ? "unknown" : modId;
        return id + "-" + type.name().toLowerCase() + ".toml";
    }

    public String getModId() {
        return modId;
    }

    public Type getType() {
        return type;
    }

    public String getFileName() {
        return fileName;
    }

    public ForgeConfigSpec getSpec() {
        return spec;
    }

    /** @return the target config file path */
    public Path getFullFilePath() {
        String dir = System.getProperty("aprism.configDir", "config");
        return Path.of(dir).resolve(fileName);
    }

    /**
     * Loads persisted key/value pairs, if the file exists.
     *
     * @return number of persisted lines applied
     */
    public int loadFromDisk() {
        Path file = getFullFilePath();
        if (!Files.isRegularFile(file)) {
            return 0;
        }
        int applied = 0;
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                spec.applyLoaded(trimmed.substring(0, eq).trim(),
                        trimmed.substring(eq + 1).trim());
                applied++;
            }
        } catch (IOException ignored) {
            // Fail-safe: defaults remain active when the file cannot be read.
        }
        return applied;
    }

    /**
     * Writes all current values to disk.
     */
    public void writeToDisk() {
        Path file = getFullFilePath();
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            StringBuilder out = new StringBuilder();
            out.append("# ").append(modId).append(' ').append(type)
                    .append(" config (Aprism Forge-Support simplified format)\n");
            for (ForgeConfigSpec.ConfigValue<?> value : spec.getValues()) {
                out.append(value.getPath()).append('=')
                        .append(value.serializeValue()).append('\n');
            }
            Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new IllegalStateException("Failed to save Forge config " + file, failure);
        }
    }
}