/*
Purpose: Provide build-time application configuration constants.
Classes: AppConfig.
*/
package com.gigbycity.app.config;

import com.gigbycity.app.BuildConfig;

public final class AppConfig {
    public static final String BACKEND_URL = BuildConfig.BACKEND_URL;
    public static final String APP_VERSION = BuildConfig.APP_VERSION;
    public static final int MAX_TICKETS_PER_USER = 10;
    public static final int FEED_PAGE_SIZE = 20;
    public static final int ORGANIZER_LIMIT = 100;

    private AppConfig() {
    }
}
