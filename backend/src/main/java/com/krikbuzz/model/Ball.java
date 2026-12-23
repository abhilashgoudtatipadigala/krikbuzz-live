package com.krikbuzz.model;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="balls",uniqueConstraints=@UniqueConstraint(columnNames={"match_id","seq"}))
public class Ball {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="match_id",nullable=false) public String matchId;
 @Column(nullable=false) public long seq;
 public String batterName=""; public int innings; public int overNumber; public int ballInOver; public int runs; public int batterRuns; public int wickets; public boolean legal=true; public String event=""; public String commentary="";
 public Instant createdAt=Instant.now();
 public Ball(){}
}
