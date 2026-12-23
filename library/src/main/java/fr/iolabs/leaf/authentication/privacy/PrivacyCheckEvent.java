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
 * {@code parent}, {@code field} et {@code ancestors} situent la ressource dans la réponse.
 */
public class PrivacyCheckEvent<T> extends ApplicationEvent implements ResolvableTypeProvider {

	private static final long serialVersionUID = 1L;

	private final T resource;
	private final PrivacyViewer viewer;
	private final PrivacyMeta meta;
	private final Object parent;
	private final String field;
	private final List<Object> ancestors;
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
		this(source, resource, resourceType, viewer, meta, null, null, List.of());
	}

	public PrivacyCheckEvent(Object source, T resource, PrivacyViewer viewer, PrivacyMeta meta, Object parent,
			String field, List<Object> ancestors) {
		this(source, resource, resourceTypeOf(resource), viewer, meta, parent, field, ancestors);
	}

	public PrivacyCheckEvent(Object source, T resource, Class<T> resourceType, PrivacyViewer viewer, PrivacyMeta meta,
			Object parent, String field, List<Object> ancestors) {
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
		this.parent = parent;
		this.field = field;
		this.ancestors = ancestors == null ? List.of() : List.copyOf(ancestors);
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
	 * Objet qui contient la ressource. {@code null} si la ressource est la racine
	 * ou un élément d'une collection racine.
	 */
	public Object parent() {
		return this.parent;
	}

	/**
	 * Nom du champ du parent, ou du champ qui portait la collection. {@code null}
	 * à la racine.
	 */
	public String field() {
		return this.field;
	}

	/**
	 * Chaîne des parents, de la racine jusqu'au parent immédiat. Les collections
	 * traversées n'y figurent pas.
	 */
	public List<Object> ancestors() {
		return this.ancestors;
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
