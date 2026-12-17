package ai.dbmind.api.connection.application;

import ai.dbmind.api.connection.domain.ConnectionSecret;
import ai.dbmind.api.connection.domain.Endpoint;
import ai.dbmind.api.connection.domain.TestOutcome;

/**
 * Port: tries to connect and reports what the account can do. Implementations refuse hosts on
 * blocked networks, bound how many tests run at once, and enforce a time limit.
 */
public interface ConnectionTester {

    TestOutcome test(Endpoint endpoint, ConnectionSecret secret);
}
