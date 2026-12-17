/**
 * Discovery: queues and reports runs that read a connected database's structure. The work itself
 * happens in the collector application, which takes queued runs from the shared database; this
 * module never connects to customer databases.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Discovery")
package ai.dbmind.api.discovery;
