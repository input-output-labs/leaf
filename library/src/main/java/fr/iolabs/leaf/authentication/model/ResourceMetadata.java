package fr.iolabs.leaf.authentication.model;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

public class ResourceMetadata {
	protected ZonedDateTime creationDate;
	protected ZonedDateTime lastModification;

	private ResourceMetadata() {
	}

	public static ResourceMetadata create() {
		ResourceMetadata newResourceMetadata = new ResourceMetadata();
		ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
		newResourceMetadata.creationDate = now;
		newResourceMetadata.lastModification = now;
		return newResourceMetadata;
	}

	public void updateLastModification() {
		this.lastModification = ZonedDateTime.now(ZoneOffset.UTC);
	}

	public ZonedDateTime getCreationDate() {
		return creationDate;
	}

	public void setCreationDate(ZonedDateTime creationDate) {
		this.creationDate = creationDate;
	}

	public ZonedDateTime getLastModification() {
		return lastModification;
	}

	public void setLastModification(ZonedDateTime lastModification) {
		this.lastModification = lastModification;
	}
}
