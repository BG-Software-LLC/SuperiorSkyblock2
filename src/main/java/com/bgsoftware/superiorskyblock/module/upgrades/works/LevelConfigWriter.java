package com.bgsoftware.superiorskyblock.module.upgrades.works;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.config.CommentedConfiguration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Writes some values of a level in its config file, and leaves the other lines as the admin wrote them.
 * Saving the whole config copies the comments of the settings to every level that has the same keys.
 */
public class LevelConfigWriter {

    private static final Pattern KEY_PATTERN = Pattern.compile("^ *(['\"]?)(.+?)\\1:(?: .*)?$");

    private LevelConfigWriter() {

    }

    /**
     * @param config  The config with the new values.
     * @param section The section of the level in that config.
     * @param keys    The keys that were changed.
     */
    public static void save(File file, CommentedConfiguration config, ConfigurationSection section, Collection<String> keys) throws Exception {
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        String newText = replaceKeys(text, section, keys);

        if (newText != null && getValues(newText).equals(getValues(config))) {
            Files.write(file.toPath(), newText.getBytes(StandardCharsets.UTF_8));
        } else {
            // The file is written in an unusual way: the values matter more than the comments.
            config.save(file);
        }
    }

    @Nullable
    static String replaceKeys(String text, ConfigurationSection section, Collection<String> keys) {
        String lineSeparator = text.contains("\r\n") ? "\r\n" : "\n";
        List<String> lines = new ArrayList<>(Arrays.asList(text.split("\r?\n", -1)));

        int[] level = {-1, lines.size()};
        for (String key : section.getCurrentPath().split("\\.")) {
            level = findKey(lines, level[0] + 1, level[1], key);
            if (level == null)
                return null;
        }

        int end = level[1];
        for (String key : keys) {
            int firstChild = nextValue(lines, level[0] + 1, end);
            if (firstChild >= end)
                return null;

            YamlConfiguration value = new YamlConfiguration();
            value.set(key, section.get(key));
            StringBuilder indent = new StringBuilder();
            for (int i = getIndent(lines.get(firstChild)); i > 0; --i)
                indent.append(' ');
            List<String> newLines = new ArrayList<>();
            for (String line : value.saveToString().split("\r?\n"))
                newLines.add(indent + line);

            int[] oldLines = findKey(lines, level[0] + 1, end, key);
            if (oldLines == null)
                oldLines = new int[]{end, end};
            lines.subList(oldLines[0], oldLines[1]).clear();
            lines.addAll(oldLines[0], newLines);
            end += newLines.size() - (oldLines[1] - oldLines[0]);
        }

        return String.join(lineSeparator, lines);
    }

    /**
     * @return The line of the key and the line after its value, or null if it isn't between these lines.
     */
    @Nullable
    private static int[] findKey(List<String> lines, int start, int end, String key) {
        int line = nextValue(lines, start, end);
        if (line >= end)
            return null;

        int indent = getIndent(lines.get(line));
        for (; line < end; line = nextValue(lines, line + 1, end)) {
            Matcher matcher = KEY_PATTERN.matcher(lines.get(line));
            if (getIndent(lines.get(line)) != indent || !matcher.matches() || !matcher.group(2).equals(key))
                continue;

            // The comments after the value belong to the next key.
            int valueEnd = line + 1;
            for (int next = nextValue(lines, valueEnd, end); next < end; next = nextValue(lines, valueEnd, end)) {
                int nextIndent = getIndent(lines.get(next));
                // Lists can have the same indent as their key.
                if (nextIndent < indent || (nextIndent == indent && !lines.get(next).trim().startsWith("-")))
                    break;
                valueEnd = next + 1;
            }
            return new int[]{line, valueEnd};
        }

        return null;
    }

    private static int nextValue(List<String> lines, int start, int end) {
        while (start < end && (lines.get(start).trim().isEmpty() || lines.get(start).trim().startsWith("#")))
            ++start;
        return start;
    }

    private static int getIndent(String line) {
        int indent = 0;
        while (indent < line.length() && line.charAt(indent) == ' ')
            ++indent;
        return indent;
    }

    private static Map<String, String> getValues(String text) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(text);
        return getValues(config);
    }

    private static Map<String, String> getValues(ConfigurationSection config) {
        Map<String, String> values = new TreeMap<>();
        config.getValues(true).forEach((path, value) -> {
            if (!(value instanceof ConfigurationSection))
                values.put(path, String.valueOf(value));
        });
        return values;
    }

}
