package com.ricemill.administration.document.repository;

import com.ricemill.administration.document.entity.DocumentSequenceEntity;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Repository;

@Repository
public class DocumentNumberRepository {
    private final DocumentSequenceJpaRepository sequences;

    public DocumentNumberRepository(DocumentSequenceJpaRepository sequences) {
        this.sequences = sequences;
    }

    public long nextSequence(long millId, String documentType, String financialYear) {
        sequences.insertIfMissing(millId, documentType, financialYear);
        DocumentSequenceEntity sequence = sequences.findForUpdate(millId, documentType, financialYear)
            .orElseThrow(() -> new EmptyResultDataAccessException(1));
        long currentNumber = sequence.getNextNumber();
        sequence.setNextNumber(currentNumber + 1);
        return currentNumber;
    }
}
