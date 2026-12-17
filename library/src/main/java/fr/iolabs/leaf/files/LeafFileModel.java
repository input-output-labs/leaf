package fr.iolabs.leaf.files;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class LeafFileModel {
    private String id;
    private ZonedDateTime uploadDateTime;
    private byte[] file;
    private String uploaderAccountId;
    private String contentType;
    private String url;

    public static LeafFileModel from(String contentType, String uploaderAccountId) {
        return LeafFileModel.from(null, contentType, uploaderAccountId);
    }

    public static LeafFileModel from(byte[] fileBytes, String contentType, String uploaderAccountId) {
        LeafFileModel file = new LeafFileModel();
        file.uploadDateTime = ZonedDateTime.now(ZoneOffset.UTC);
        file.file = fileBytes;
        file.uploaderAccountId = uploaderAccountId;
        file.contentType = contentType;
        return file;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public ZonedDateTime getUploadDateTime() {
        return uploadDateTime;
    }

    public void setUploadDateTime(ZonedDateTime uploadDateTime) {
        this.uploadDateTime = uploadDateTime;
    }

    @JsonIgnore
    public byte[] getFile() {
        return file;
    }

    public void setFile(byte[] file) {
        this.file = file;
    }

    public String getUploaderAccountId() {
        return uploaderAccountId;
    }

    public void setUploaderAccountId(String uploaderAccountId) {
        this.uploaderAccountId = uploaderAccountId;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}
}
