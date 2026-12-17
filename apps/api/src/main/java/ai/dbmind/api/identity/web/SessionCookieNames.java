package ai.dbmind.api.identity.web;

/** Cookie names shared by the web layer and the frontend. Changing them logs everyone out. */
final class SessionCookieNames {

    static final String ACCESS = "dbmind_access";
    static final String REFRESH = "dbmind_refresh";

    private SessionCookieNames() {}
}
