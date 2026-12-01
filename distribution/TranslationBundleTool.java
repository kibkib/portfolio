import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.TreeSet;

import name.abuchen.portfolio.build.rbe.BundleEntry;
import name.abuchen.portfolio.build.rbe.PropertiesGenerator;
import name.abuchen.portfolio.build.rbe.PropertiesParser;

/** Offline adapter for PP's canonical formatter and Java's runtime parsers. */
public class TranslationBundleTool
{
    private static String decode(String value)
    {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String encode(String value)
    {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static Properties load(String text) throws Exception
    {
        var properties = new Properties()
        {
            @Override
            public synchronized Object put(Object key, Object value)
            {
                if (containsKey(key))
                    throw new IllegalArgumentException("Duplicate active property: " + key);
                return super.put(key, value);
            }
        };
        properties.load(new StringReader(text));
        return properties;
    }

    private static List<String> arguments(String pattern)
    {
        var arguments = new ArrayList<String>();
        boolean quoted = false;
        for (int index = 0; index < pattern.length(); index++)
        {
            char current = pattern.charAt(index);
            if (current == '\'')
            {
                if (index + 1 < pattern.length() && pattern.charAt(index + 1) == '\'')
                    index++;
                else
                    quoted = !quoted;
            }
            else if (!quoted && current == '{')
            {
                var matcher = java.util.regex.Pattern.compile("\\{(\\d+)\\s*(?:,\\s*(number|date|time|choice)\\s*[,}]|})")
                                .matcher(pattern.substring(index));
                if (matcher.lookingAt())
                    arguments.add(matcher.group(1) + ":" + (matcher.group(2) == null ? "plain" : matcher.group(2)));
            }
        }
        arguments.sort(String::compareTo);
        return new ArrayList<>(new TreeSet<>(arguments));
    }

    public static void main(String[] args) throws Exception
    {
        if (args[0].equals("dump"))
        {
            for (String file : Files.readAllLines(Path.of(args[1])))
            {
                var values = load(Files.readString(Path.of(file)));
                for (String key : values.stringPropertyNames().stream().sorted().toList())
                    System.out.println(encode(file) + "\t" + encode(key) + "\t" + encode(values.getProperty(key)));
            }
        }
        else if (args[0].equals("write"))
        {
            Path file = Path.of(args[1]);
            String original = Files.exists(file) ? Files.readString(file) : "";
            var expected = load(original);
            var bundle = PropertiesParser.parse(original);
            for (String line : Files.readAllLines(Path.of(args[2])))
            {
                String[] parts = line.split("\t", -1);
                String key = decode(parts[0]);
                String value = decode(parts[1]);
                var previous = bundle.getEntry(key);
                if (previous != null && previous.isCommented())
                    throw new IllegalArgumentException("Commented key requires review: " + key);
                bundle.addEntry(new BundleEntry(key, value, previous == null ? null : previous.getComment()));
                // Properties.put here must allow updates; retain the duplicate-checking loader for input only.
                expected.remove(key);
                expected.put(key, value);
            }
            String generated = PropertiesGenerator.generate(bundle);
            if (!load(generated).equals(expected))
                throw new IllegalArgumentException("Canonical generation changed runtime property values: " + file);
            Files.writeString(file, generated);
        }
        else if (args[0].equals("message-format"))
        {
            for (String line : Files.readAllLines(Path.of(args[1])))
            {
                String[] parts = line.split("\t", -1);
                String source = decode(parts[0]);
                String target = decode(parts[1]);
                String issue = "";
                try
                {
                    new MessageFormat(source, Locale.ENGLISH);
                    new MessageFormat(target, Locale.forLanguageTag("cs-CZ"));
                    var sourceArguments = arguments(source);
                    var targetArguments = arguments(target);
                    if (parts.length > 2 && parts[2].equals("numeric-choice"))
                    {
                        sourceArguments = sourceArguments.stream().map(a -> a.replace(":choice", ":plain")).distinct().sorted().toList();
                        targetArguments = targetArguments.stream().map(a -> a.replace(":choice", ":plain")).distinct().sorted().toList();
                    }
                    if (!sourceArguments.equals(targetArguments))
                        issue = "MessageFormat arguments/types or apostrophe quoting differ: "
                                        + arguments(source) + " -> " + arguments(target);
                }
                catch (IllegalArgumentException ex)
                {
                    issue = "Invalid MessageFormat: " + ex.getMessage();
                }
                System.out.println(encode(issue));
            }
        }
        else
            throw new IllegalArgumentException("Unknown operation");
    }
}
