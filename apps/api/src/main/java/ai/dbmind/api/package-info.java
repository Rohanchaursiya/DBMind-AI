/**
 * DBMind API: a modular monolith. Each direct sub-package is a Spring Modulith application module
 * (identity, workspace, connection, ...). Modules depend on each other only through their published
 * API packages or through domain events; {@code ModularityTests} enforces this.
 */
package ai.dbmind.api;
