package com.example.dms;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="dms_users")
class DmsUser {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(unique=true,nullable=false) public String username;
 @Column(unique=true) public String email;
 @Column(nullable=false) public String passwordHash;
 public String totpSecret;
 public boolean totpEnabled=false;
 public String role="USER";
 public String organization="default";
 public Instant createdAt=Instant.now();
}
@Entity @Table(name="documents")
class DocumentRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String originalName;
 public String storedName;
 public String contentType;
 public long size;
 public String sha256;
 public String owner;
 public String organization;
 public Instant createdAt=Instant.now();
}
@Entity @Table(name="audit_events")
class AuditEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String actor;
 public String action;
 public String objectType;
 public String objectId;
 public String remoteAddress;
 public Instant createdAt=Instant.now();
}
