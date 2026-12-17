package fr.iolabs.leaf.authentication.model.authentication;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Set;

public class PrivateToken {

    private String name;
    private ZonedDateTime created;
    private LocalDate expiration;
    private String accountId;
    private String secretKey;
    private Set<String> scopes;

    public PrivateToken() {
        this(null, null,null,null);
    }

    public PrivateToken(String name, String accountId, LocalDate expiration, String secretKey) {
        this.name = name;
        this.accountId = accountId;
        this.expiration = expiration;
        this.secretKey = secretKey;
        this.scopes = new HashSet<>();
    }

    public PrivateToken(PrivateToken from) {
        this.name = from.name;
        this.created = from.created;
        this.expiration = from.expiration;
        this.accountId = from.accountId;
        this.secretKey = from.secretKey;
        this.scopes = from.scopes == null ? new HashSet<>() : new HashSet<>(from.scopes);
	}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }


    public ZonedDateTime getCreated() {
        return created;
    }

    public void setCreated(ZonedDateTime created) {
        this.created = created;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public LocalDate getExpiration() {
        return expiration;
    }

    public void setExpiration(LocalDate expiration) {
        this.expiration = expiration;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public Set<String> getScopes() {
        return scopes;
    }

    public void setScopes(Set<String> scopes) {
        this.scopes = scopes;
    }
}
