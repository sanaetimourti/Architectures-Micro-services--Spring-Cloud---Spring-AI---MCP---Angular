package org.sid.timourtisana.credit.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="telegram_account_links", uniqueConstraints={
        @UniqueConstraint(name="uk_telegram_chat",columnNames="telegramChatId"),
        @UniqueConstraint(name="uk_telegram_code",columnNames="linkCode")
})
public class TelegramAccountLink {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true,length=80) private String telegramChatId;
    @Column(nullable=false,unique=true,length=12) private String linkCode;
    @Column(nullable=false,length=160) private String ownerSubject;
    @Column(nullable=false) private Instant expiresAt;
    @Column(nullable=false) private Instant linkedAt;
    protected TelegramAccountLink() {}
    public TelegramAccountLink(String code,String owner,Instant expiry) {
        this.linkCode=code;this.ownerSubject=owner;this.expiresAt=expiry;this.linkedAt=Instant.now();
    }
    public boolean expired(){return Instant.now().isAfter(expiresAt);}
    public void associate(String chatId){this.telegramChatId=chatId;}
    public String getTelegramChatId(){return telegramChatId;}
    public String getLinkCode(){return linkCode;}
    public String getOwnerSubject(){return ownerSubject;}
}