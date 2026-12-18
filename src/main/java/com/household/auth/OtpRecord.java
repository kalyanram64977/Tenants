package com.household.auth;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="email_verification_otps")
public class OtpRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String email;
 @Column(name="otp_hash",nullable=false) private String otpHash;
 @Column(name="expires_at",nullable=false) private Instant expiresAt;
 @Column(name="created_at",insertable=false,updatable=false) private Instant createdAt;
 @Column(nullable=false) private int attempts;
 @Column(nullable=false) private boolean consumed;
 protected OtpRecord(){}
 public OtpRecord(String email,String hash,Instant expiry){this.email=email;this.otpHash=hash;this.expiresAt=expiry;}
 public String getEmail(){return email;} public String getOtpHash(){return otpHash;} public Instant getExpiresAt(){return expiresAt;}
 public int getAttempts(){return attempts;} public void incrementAttempts(){attempts++;} public boolean isConsumed(){return consumed;} public void consume(){consumed=true;}
}
