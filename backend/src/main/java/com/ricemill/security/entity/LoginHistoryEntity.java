package com.ricemill.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "login_history")
public class LoginHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Column(nullable = false, length = 80)
    private String username;

    @Column(nullable = false)
    private boolean succeeded;

    @Column(name = "remote_address", length = 64)
    private String remoteAddress;

    protected LoginHistoryEntity() {}

    public LoginHistoryEntity(UserEntity user, String username, boolean succeeded, String remoteAddress) {
        this.user = user;
        this.username = username;
        this.succeeded = succeeded;
        this.remoteAddress = remoteAddress;
    }
}
