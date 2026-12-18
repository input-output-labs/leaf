package fr.iolabs.leaf.common.annotations;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Expose la méthode dans le catalogue MCP.
 * Le nom doit être unique parmi les tools, et unique parmi les resources.
 */
@Retention(RUNTIME)
@Target(METHOD)
public @interface MCPInclude {

	String name();

	String description();
}
