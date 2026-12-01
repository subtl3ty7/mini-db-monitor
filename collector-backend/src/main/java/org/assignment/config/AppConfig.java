package org.assignment.config;

import static org.assignment.config.EnvUtils.*;

public record AppConfig(String dbUrl, String dbUser, String dbPass, int pollSeconds) {
    public static AppConfig fromEnv() {
        return new AppConfig(
                parseString(DB_URL_ENV_KEY),
                parseString(DB_USER_ENV_KEY),
                parseString(DB_PASS_ENV_KEY),
                parsePositiveInt(POLL_SECONDS_ENV_KEY, POLL_SECONDS_DEFAULT));
    }

    @Override
    public String toString() {
        return "Config[dbUrl=" + dbUrl + ", dbUser=" + dbUser + ", dbPass=***, pollSeconds=" + pollSeconds + "]";
    }
}
