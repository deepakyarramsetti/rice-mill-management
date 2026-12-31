package com.ricemill.administration.masters.entity;

import com.ricemill.administration.masters.dto.ImportRow;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SourceType;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "opening_balance_import_batches")
public class ImportBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "uploaded_by", nullable = false)
    private long uploadedBy;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "row_count", nullable = false)
    private int rowCount;

    @Column(name = "valid_rows", nullable = false)
    private int validRows;

    @Column(name = "error_rows", nullable = false)
    private int errorRows;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rows_json", nullable = false, columnDefinition = "json")
    private List<ImportRow> rows;

    @Column(name = "created_at", nullable = false)
    @CreationTimestamp(source = SourceType.DB)
    private Instant createdAt;

    @Column(name = "committed_at")
    private Instant committedAt;

    protected ImportBatch() {}

    public ImportBatch(long millId, long uploadedBy, String status, int rowCount, int validRows, int errorRows,
                       List<ImportRow> rows) {
        this.millId = millId;
        this.uploadedBy = uploadedBy;
        this.status = status;
        this.rowCount = rowCount;
        this.validRows = validRows;
        this.errorRows = errorRows;
        this.rows = rows;
    }

    public Long getId() { return id; }
    public long getMillId() { return millId; }
    public long getUploadedBy() { return uploadedBy; }
    public String getStatus() { return status; }
    public int getRowCount() { return rowCount; }
    public int getValidRows() { return validRows; }
    public int getErrorRows() { return errorRows; }
    public List<ImportRow> getRows() { return rows; }
}
