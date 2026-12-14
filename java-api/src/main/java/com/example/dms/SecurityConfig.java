package com.example.dms;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(12); }
 @Bean SecurityFilterChain filterChain(HttpSecurity http, JwtFilter filter) throws Exception {
  return http.csrf(c->c.disable()).cors(c->c.disable())
   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/auth/**","/health","/","/app.css","/app.js").permitAll()
     .requestMatchers(HttpMethod.OPTIONS,"/**").permitAll().anyRequest().authenticated())
   .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class).build();
 }
}
@Component
class JwtService {
 private final SecretKey key;
 JwtService(@Value("${app.jwt-secret}") String secret) {
  if(secret.getBytes(StandardCharsets.UTF_8).length<64) throw new IllegalStateException("JWT_SECRET must be at least 64 bytes");
  key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
 }
 String issue(String username,String org,String role) {
  return Jwts.builder().subject(username).claim("org",org).claim("role",role)
   .issuedAt(new java.util.Date()).expiration(new java.util.Date(System.currentTimeMillis()+3600000))
   .signWith(key).compact();
 }
 Claims parse(String token){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload(); }
}
@Component
class JwtFilter extends OncePerRequestFilter {
 private final JwtService jwt;
 JwtFilter(JwtService jwt){this.jwt=jwt;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
  String h=req.getHeader("Authorization");
  if(h!=null && h.startsWith("Bearer ")) try {
   Claims c=jwt.parse(h.substring(7));
   var auth=new UsernamePasswordAuthenticationToken(c.getSubject(),null,
     List.of(new SimpleGrantedAuthority("ROLE_"+c.get("role",String.class))));
   auth.setDetails(c.get("org")); org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
  } catch(Exception ignored) { }
  chain.doFilter(req,res);
 }
}
