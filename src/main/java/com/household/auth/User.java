package com.household.auth;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="full_name",nullable=false,length=120) private String fullName;
 @Column(nullable=false,length=180) private String email;
 @Column(name="password_hash",nullable=false) private String passwordHash;
 @Column(name="email_verified",nullable=false) private boolean emailVerified;
 @Column(name="created_at",insertable=false,updatable=false) private Instant createdAt;
 protected User(){}
 public User(String fullName,String email,String passwordHash){this.fullName=fullName;this.email=email;this.passwordHash=passwordHash;}
 public Long getId(){return id;} public String getFullName(){return fullName;} public String getEmail(){return email;}
 public String getPasswordHash(){return passwordHash;} public boolean isEmailVerified(){return emailVerified;}
 public void setEmailVerified(boolean value){emailVerified=value;}
}
