package com.ricemill.common.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "mills")
public class MillSettingsEntity {
    @Id
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 500)
    private String address;

    @Column(length = 15)
    private String gstin;

    @Column(name = "state_code", length = 2)
    private String stateCode;

    @Column(length = 30)
    private String phone;

    @Column(name = "bank_name", length = 160)
    private String bankName;

    @Column(name = "bank_account_number", length = 80)
    private String bankAccountNumber;

    @Column(name = "bank_ifsc", length = 11)
    private String bankIfsc;

    @Column(name = "logo_filename", length = 255)
    private String logoFilename;

    @Column(name = "logo_content_type", length = 100)
    private String logoContentType;

    @Lob
    @Column(name = "logo_data")
    private byte[] logoData;

    protected MillSettingsEntity() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getGstin() { return gstin; }
    public String getStateCode() { return stateCode; }
    public String getPhone() { return phone; }
    public String getBankName() { return bankName; }
    public String getBankAccountNumber() { return bankAccountNumber; }
    public String getBankIfsc() { return bankIfsc; }
    public String getLogoFilename() { return logoFilename; }
    public String getLogoContentType() { return logoContentType; }
    public byte[] getLogoData() { return logoData; }

    public void setName(String name) { this.name = name; }
    public void setAddress(String address) { this.address = address; }
    public void setGstin(String gstin) { this.gstin = gstin; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public void setBankAccountNumber(String bankAccountNumber) { this.bankAccountNumber = bankAccountNumber; }
    public void setBankIfsc(String bankIfsc) { this.bankIfsc = bankIfsc; }
    public void setLogoFilename(String logoFilename) { this.logoFilename = logoFilename; }
    public void setLogoContentType(String logoContentType) { this.logoContentType = logoContentType; }
    public void setLogoData(byte[] logoData) { this.logoData = logoData; }
}
