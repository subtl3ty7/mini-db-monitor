package org.assignment.config;

public class EnvUtils {

    public static final String DB_URL_ENV_KEY = "DB_URL";
    public static final String DB_USER_ENV_KEY = "DB_USER";
    public static final String DB_PASS_ENV_KEY = "DB_PASS";
    public static final String POLL_SECONDS_ENV_KEY = "POLL_SECONDS";
    public static final int POLL_SECONDS_DEFAULT = 15;

    private EnvUtils() {
    }

    /**
     * Parses a string value from an env variable. Fail-fast if null or empty.
     *
     * @param name
     * @return positive integer parsed from an environment variable (OS)
     */
    public static String parseString(String name) {
        String rawInput = System.getenv().get(name);

        if (rawInput == null || rawInput.isBlank()) {
            throw new IllegalStateException(name + "must not be null or empty!");
        }

        return rawInput.trim();
    }

    /**
     * Validates and converts an env variable to a positive integer in a fail-fast way.
     *
     * @param name
     * @param defaultValue
     * @return positive integer parsed from an environment variable (OS)
     */
    public static int parsePositiveInt(String name, int defaultValue) {
        String rawInput = System.getenv().get(name);

        if (rawInput == null || rawInput.isBlank()) return defaultValue;

        try {
            int value = Integer.parseInt(rawInput.trim());
            if (value <= 0) {
                throw new IllegalStateException(name + " must be greater than 0, got: " + value);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalStateException(name + " must be a whole number, got: '" + rawInput + "'", e);
        }
    }
}
