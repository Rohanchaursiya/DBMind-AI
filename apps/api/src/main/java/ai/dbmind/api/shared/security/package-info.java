/**
 * Security baseline. Modules publish the endpoints they expose without authentication through
 * {@link ai.dbmind.api.shared.security.PublicEndpoints}; everything else requires a signed-in user.
 */
@org.springframework.modulith.NamedInterface("security")
package ai.dbmind.api.shared.security;
