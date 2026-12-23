package com.krikbuzz.model;
import jakarta.persistence.*;
@Entity @Table(name="predictions",uniqueConstraints=@UniqueConstraint(columnNames={"user_id","match_id","innings","over_number"}))
public class Prediction {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="user_id",nullable=false) public Long userId; @Column(name="match_id",nullable=false) public String matchId; public int innings; @Column(name="over_number",nullable=false) public int overNumber; public String bucket; public Integer points;
 public Prediction(){}
}
