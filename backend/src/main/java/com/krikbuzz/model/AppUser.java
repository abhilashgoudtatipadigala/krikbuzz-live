package com.krikbuzz.model;
import jakarta.persistence.*;
@Entity @Table(name="app_users")
public class AppUser {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true) public String email;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false) public String name;
 @Column(nullable=false) public String role="FAN";
 public AppUser(){}
 public AppUser(String email,String passwordHash,String name,String role){this.email=email;this.passwordHash=passwordHash;this.name=name;this.role=role;}
}
