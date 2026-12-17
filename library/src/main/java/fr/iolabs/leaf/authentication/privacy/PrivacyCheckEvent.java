package fr.iolabs.leaf.authentication.privacy;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.ApplicationEvent;
import org.springframework.core.ResolvableType;
import org.springframework.core.ResolvableTypeProvider;

/**
 * Signal qu'une ressource va sortir dans la réponse.
 * Le type générique est visible des {@code @EventListener} : un listener déclaré sur
 * {@code PrivacyCheckEvent<LeafAccount>} ne reçoit que les comptes.
 */
public class PrivacyCheckEvent<T> extends ApplicationEvent implements ResolvableTypeProvider {

	private static final long serialVersionUID = 1L;

	private final T resource;
	private final PrivacyViewer viewer;
	private final PrivacyMeta meta;
	private final ResolvableType resolvableType;
	private final List<Class<?>> handlers = new ArrayList<>();

	public PrivacyCheckEvent(Object source, T resource, PrivacyViewer viewer) {
		this(source, resource, resourceTypeOf(resource), viewer, PrivacyMeta.none());
	}

	public PrivacyCheckEvent(Object source, T resource, Class<T> resourceType, PrivacyViewer viewer) {
		this(source, resource, resourceType, viewer, PrivacyMeta.none());
	}

	public PrivacyCheckEvent(Object source, T resource, PrivacyViewer viewer, PrivacyMeta meta) {
		this(source, resource, resourceTypeOf(resource), viewer, meta);
	}

	public PrivacyCheckEvent(Object source, T resource, Class<T> resourceType, PrivacyViewer viewer, PrivacyMeta meta) {
		super(source);
		if (resource == null) {
			throw new IllegalArgumentException("resource is required");
		}
		if (resourceType == null) {
			throw new IllegalArgumentException("resourceType is required");
		}
		if (viewer == null) {
			throw new IllegalArgumentException("viewer is required");
		}
		this.resource = resource;
		this.viewer = viewer;
		this.meta = meta == null ? PrivacyMeta.none() : meta;
		this.resolvableType = ResolvableType.forClassWithGenerics(getClass(), resourceType);
	}

	private static <T> Class<T> resourceTypeOf(T resource) {
		if (resource == null) {
			return null;
		}
		@SuppressWarnings("unchecked")
		Class<T> type = (Class<T>) resource.getClass();
		return type;
	}

	@Override
	public ResolvableType getResolvableType() {
		return this.resolvableType;
	}

	public T resource() {
		return this.resource;
	}

	public PrivacyViewer viewer() {
		return this.viewer;
	}

	public PrivacyMeta meta() {
		return this.meta;
	}

	/**
	 * Le listener s'enregistre ici. L'intercepteur logue ensuite cette liste.
	 */
	public void handledBy(Class<?> listener) {
		if (listener == null) {
			throw new IllegalArgumentException("listener is required");
		}
		this.handlers.add(listener);
	}

	public List<Class<?>> handlers() {
		return List.copyOf(this.handlers);
	}
}
