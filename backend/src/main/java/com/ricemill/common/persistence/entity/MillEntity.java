package com.ricemill.common.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "mills")
public class MillEntity {
    @Id
    private Long id;

    protected MillEntity() {}

    public Long getId() {
        return id;
    }
}
