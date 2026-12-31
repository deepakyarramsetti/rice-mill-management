package com.ricemill.administration.document.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "document_sequences")
public class DocumentSequenceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "document_type", nullable = false, length = 32)
    private String documentType;

    @Column(name = "financial_year", nullable = false, length = 7)
    private String financialYear;

    @Column(name = "next_number", nullable = false)
    private Long nextNumber;

    protected DocumentSequenceEntity() {}

    public Long getNextNumber() {
        return nextNumber;
    }

    public void setNextNumber(Long nextNumber) {
        this.nextNumber = nextNumber;
    }
}
