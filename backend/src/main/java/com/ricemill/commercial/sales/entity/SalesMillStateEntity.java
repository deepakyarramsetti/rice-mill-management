package com.ricemill.commercial.sales.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "mills")
public class SalesMillStateEntity {
    @Id
    private Long id;

    @Column(name = "state_code", length = 2)
    private String stateCode;

    protected SalesMillStateEntity() {
    }

    public String getStateCode() {
        return stateCode;
    }
}
