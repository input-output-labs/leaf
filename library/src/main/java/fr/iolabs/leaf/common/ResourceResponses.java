package fr.iolabs.leaf.common;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

public final class ResourceResponses {

	private ResourceResponses() {
	}

	public static <T> ResponseEntity<T> created(T body) {
		return ResponseEntity.status(HttpStatus.CREATED).body(body);
	}

	public static <T> ResponseEntity<T> created(Object id, T body) {
		if (id == null) {
			return created(body);
		}
		URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(id).toUri();
		return ResponseEntity.created(location).body(body);
	}
}
