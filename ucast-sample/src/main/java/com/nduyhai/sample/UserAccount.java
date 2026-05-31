package com.nduyhai.sample;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class UserAccount {
    @Id
    @GeneratedValue
    private Long id;

    private String tenantId;
    private String name;
    private int age;

    protected UserAccount() {
    }

    public UserAccount(String tenantId, String name, int age) {
        this.tenantId = tenantId;
        this.name = name;
        this.age = age;
    }

    public Long getId() {
        return id;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }
}
