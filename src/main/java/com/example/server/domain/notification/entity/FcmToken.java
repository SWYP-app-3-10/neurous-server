package com.example.server.domain.notification.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Builder
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class FcmToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "token_id")
    private Long tokenId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "token")
    private String token;

    @Column(name = "platform_type")
    private Platform platformType;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "last_registered_at")
    private LocalDateTime lastRegisteredAt;

    @Column(name = "last_logout_at")
    private LocalDateTime lastLogoutAt;

    public enum Platform{
        ANDROID, IOS
    }

    public void activate(Long userId, Platform platformType){
        this.userId = userId;
        this.platformType = platformType;
        this.active = true;
        this.lastRegisteredAt = LocalDateTime.now();
        this.lastLogoutAt = null;
    }

    public void deactivate(){
        this.active = false;
        this.lastLogoutAt = LocalDateTime.now();
    }


}
