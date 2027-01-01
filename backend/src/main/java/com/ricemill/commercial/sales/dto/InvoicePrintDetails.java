package com.ricemill.commercial.sales.dto;

public record InvoicePrintDetails(Seller seller, Buyer buyer, boolean snapshotAvailable) {
    public record Seller(String name, String address, String gstin, String stateCode, String phone,
                         String bankName, String bankAccountNumber, String bankIfsc, String logoDataUrl) {}

    public record Buyer(String name, String address, String gstin, String stateName, String stateCode) {}
}
