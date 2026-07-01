package kr.or.hieating.hi_eating_crawler.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public class CrawlerConfig {
    private static final String CONFIG_FILE = "application.properties";
    private static final String EXAMPLE_CONFIG_FILE = "application-example.properties";

    private final Properties properties;

    private CrawlerConfig(Properties properties) {
        this.properties = properties;
    }

    public static CrawlerConfig load() {
        Properties properties = new Properties();

        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        InputStream inputStream = classLoader.getResourceAsStream(CONFIG_FILE);
        if (inputStream == null) {
            inputStream = classLoader.getResourceAsStream(EXAMPLE_CONFIG_FILE);
        }

        try (InputStream configInputStream = inputStream) {
            if (configInputStream == null) {
                throw new IllegalStateException("Cannot find " + CONFIG_FILE + " or " + EXAMPLE_CONFIG_FILE);
            }

            properties.load(new InputStreamReader(configInputStream, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read crawler config", e);
        }

        return new CrawlerConfig(properties);
    }

    public String getRequired(String key) {
        String value = getOptional(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required config is missing: " + key);
        }
        return value.trim();
    }

    public int getInt(String key, int defaultValue) {
        String value = getOptional(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(value.trim());
    }

    public List<String> getCsv(String key) {
        return Arrays.stream(getRequired(key).split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private String getOptional(String key) {
        String systemPropertyValue = System.getProperty(key);
        if (systemPropertyValue != null) {
            return systemPropertyValue;
        }

        String environmentValue = System.getenv(toEnvironmentKey(key));
        if (environmentValue != null) {
            return environmentValue;
        }

        return properties.getProperty(key);
    }

    private static String toEnvironmentKey(String key) {
        return key.toUpperCase(Locale.ROOT)
                .replace('.', '_')
                .replace('-', '_');
    }
}
