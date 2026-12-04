package com.school.schoolMngCore.security;

import com.school.schoolMngCore.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class JwtTokenProvider {

  //  private final String SECRET_KEY = "SCHOOLSECRETKEYFORTHEADMINLOGINVALIDATIONUPDATETHESECRETEKEYISRIGHT";
  //  private final long EXPIRATION_TIME = 3600000; // 1 hour


    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}") // 1 hour default
    private long jwtExpirationMs;

    public String generateToken(User user) {

        return Jwts.builder()
                .setSubject(user.getUsername())
                .claim("role", user.getRole().name())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }
}
