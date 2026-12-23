package com.krikbuzz.security;
import io.jsonwebtoken.Jwts;import io.jsonwebtoken.security.Keys;import javax.crypto.SecretKey;import org.springframework.beans.factory.annotation.Value;import org.springframework.stereotype.Service;import java.nio.charset.StandardCharsets;import java.util.Date;
@Service public class TokenService {
 @Value("${app.jwt-secret}") private String secret;
 private SecretKey key(){return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));}
 public String create(Long id,String email,String role){return Jwts.builder().subject(id.toString()).claim("email",email).claim("role",role).issuedAt(new Date()).expiration(new Date(System.currentTimeMillis()+86400000L*7)).signWith(key()).compact();}
 public Long userId(String token){return Long.valueOf(Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().getSubject());}
 public String role(String token){return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().get("role",String.class);}
}
