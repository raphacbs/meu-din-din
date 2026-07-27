package com.meudindin.api.finance.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_user")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String cohort = "general";

    @Column(name = "app_version", nullable = false)
    private String appVersion = "1.0.0";

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "block_past_month_mutations", nullable = false)
    private boolean blockPastMonthMutations = true;

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCohort() {
        return cohort;
    }

    public void setCohort(String cohort) {
        this.cohort = cohort;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public void setAppVersion(String appVersion) {
        this.appVersion = appVersion;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isBlockPastMonthMutations() {
        return blockPastMonthMutations;
    }

    public void setBlockPastMonthMutations(boolean blockPastMonthMutations) {
        this.blockPastMonthMutations = blockPastMonthMutations;
    }
}
