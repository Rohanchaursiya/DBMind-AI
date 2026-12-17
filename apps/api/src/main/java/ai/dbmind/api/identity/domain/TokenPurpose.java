package ai.dbmind.api.identity.domain;

/** What a one-time token proves. A token for one purpose is never accepted for another. */
public enum TokenPurpose {
    EMAIL_VERIFICATION,
    PASSWORD_RESET
}
