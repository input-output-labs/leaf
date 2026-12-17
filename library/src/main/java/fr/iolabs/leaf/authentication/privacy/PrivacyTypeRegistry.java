package fr.iolabs.leaf.authentication.privacy;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.EventListener;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

/**
 * Types pour lesquels un listener {@code PrivacyCheckEvent<T>} existe.
 * Le parcours de la réponse s'arrête aux conteneurs et à ces types.
 */
@Component
public class PrivacyTypeRegistry {

	private final ApplicationContext context;
	private volatile Set<Class<?>> types;

	@Autowired
	public PrivacyTypeRegistry(ApplicationContext context) {
		this.context = context;
	}

	PrivacyTypeRegistry(Set<Class<?>> types) {
		this.context = null;
		this.types = types == null ? Set.of() : Set.copyOf(types);
	}

	public boolean hasTypes() {
		return !types().isEmpty();
	}

	public boolean isPrivacyType(Class<?> candidate) {
		if (candidate == null) {
			return false;
		}
		for (Class<?> type : types()) {
			if (type.isAssignableFrom(candidate)) {
				return true;
			}
		}
		return false;
	}

	private Set<Class<?>> types() {
		Set<Class<?>> cached = this.types;
		if (cached != null) {
			return cached;
		}
		synchronized (this) {
			if (this.types == null) {
				this.types = Collections.unmodifiableSet(scan());
			}
			return this.types;
		}
	}

	private Set<Class<?>> scan() {
		Set<Class<?>> found = new HashSet<>();
		for (String name : this.context.getBeanDefinitionNames()) {
			try {
				Class<?> type = this.context.getType(name);
				if (type == null) {
					continue;
				}
				found.addAll(resourceTypesDeclaredOn(ClassUtils.getUserClass(type)));
			} catch (RuntimeException ignored) {
				// définition incomplète ou factory bean : on passe au suivant
			}
		}
		return found;
	}

	static Set<Class<?>> resourceTypesDeclaredOn(Class<?> type) {
		Set<Class<?>> found = new HashSet<>();
		if (type == null) {
			return found;
		}
		ResolvableType listenerType = ResolvableType.forClass(type).as(ApplicationListener.class);
		if (listenerType.resolve() != null) {
			collectEvent(listenerType.getGeneric(0), found);
		}
		ReflectionUtils.doWithMethods(type, method -> collectListenerMethod(method, found));
		return found;
	}

	private static void collectListenerMethod(Method method, Set<Class<?>> found) {
		if (method.getDeclaringClass() == Object.class || method.getParameterCount() == 0) {
			return;
		}
		if (AnnotatedElementUtils.findMergedAnnotation(method, EventListener.class) == null) {
			return;
		}
		collectEvent(ResolvableType.forMethodParameter(method, 0), found);
	}

	private static void collectEvent(ResolvableType eventType, Set<Class<?>> found) {
		Class<?> raw = eventType.resolve();
		if (raw == null || !PrivacyCheckEvent.class.isAssignableFrom(raw)) {
			return;
		}
		Class<?> resourceType = eventType.getGeneric(0).resolve();
		if (resourceType != null && resourceType != Object.class) {
			found.add(resourceType);
		}
	}
}
