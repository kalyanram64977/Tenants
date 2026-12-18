package com.household.auth;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import io.jsonwebtoken.Claims;
@Service
public class JwtService {
 private final SecretKey key; private final long minutes;
 public JwtService(@Value("${app.jwt.secret:}") String secret,@Value("${app.jwt.expiration-minutes:120}") long minutes){
  if(secret==null || secret.getBytes(StandardCharsets.UTF_8).length<32) throw new IllegalStateException("Set JWT_SECRET to a random value of at least 32 characters");
  this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.minutes=minutes;
 }
 public String generate(User user){Instant now=Instant.now();return Jwts.builder().subject(user.getEmail()).issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(minutes*60))).signWith(key).compact();}
 public String extractEmail(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
}
