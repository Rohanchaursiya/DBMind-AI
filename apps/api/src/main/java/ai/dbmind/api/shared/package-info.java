/**
 * Shared kernel: building blocks every module may use (errors, ids, audit, pagination).
 * Only the packages marked {@code @NamedInterface} are visible to other modules; {@code web},
 * {@code security} and {@code infrastructure} are internal.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Shared kernel")
package ai.dbmind.api.shared;
