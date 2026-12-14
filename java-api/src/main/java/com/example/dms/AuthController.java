package com.example.dms;
import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController @RequestMapping("/api/auth")
class AuthController {
 private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 private final GoogleAuthenticator ga=new GoogleAuthenticator();
 private final Map<String,String> pending2fa=new ConcurrentHashMap<>();
 AuthController(UserRepository u,PasswordEncoder e,JwtService j){users=u;encoder=e;jwt=j;}

 record Register(String username,String password,String email,String organization){}
 record Login(String username,String password){}
 record Verify(String challengeToken,String code){}
 record Code(String code){}

 @PostMapping("/register")
 ResponseEntity<?> register(@RequestBody Register r){
  if(r.username()==null||!r.username().matches("[A-Za-z0-9._-]{3,50}")||r.password()==null||r.password().length()<12)
   return ResponseEntity.badRequest().body(Map.of("error","Username invalid or password must be at least 12 characters"));
  if(users.findByUsername(r.username()).isPresent()) return ResponseEntity.status(409).body(Map.of("error","Username already exists"));
  DmsUser u=new DmsUser();u.username=r.username();u.email=r.email();u.passwordHash=encoder.encode(r.password());
  u.organization=(r.organization()==null||r.organization().isBlank())?"default":r.organization().trim();
  users.save(u); return ResponseEntity.status(201).body(Map.of("message","Registered. Enroll 2FA after login."));
 }
 @PostMapping("/login")
 ResponseEntity<?> login(@RequestBody Login r){
  var found=users.findByUsername(r.username());
  if(found.isEmpty()||!encoder.matches(r.password(),found.get().passwordHash)) return ResponseEntity.status(401).body(Map.of("error","Invalid credentials"));
  DmsUser u=found.get();
  if(u.totpEnabled){String challenge=UUID.randomUUID().toString();pending2fa.put(challenge,u.username);return ResponseEntity.ok(Map.of("requires2fa",true,"challengeToken",challenge));}
  return ResponseEntity.ok(Map.of("requires2fa",false,"token",jwt.issue(u.username,u.organization,u.role),"warning","2FA is not enabled for this account"));
 }
 @PostMapping("/2fa/verify")
 ResponseEntity<?> verify(@RequestBody Verify r){
  String username=pending2fa.get(r.challengeToken()); if(username==null)return ResponseEntity.status(401).body(Map.of("error","Invalid or expired challenge"));
  DmsUser u=users.findByUsername(username).orElseThrow();
  try { if(r.code()==null||!r.code().matches("\\d{6}")||!ga.authorize(u.totpSecret,Integer.parseInt(r.code())))return ResponseEntity.status(401).body(Map.of("error","Invalid 2FA code")); }
  catch(Exception e){ return ResponseEntity.status(401).body(Map.of("error","Invalid 2FA code")); }
  pending2fa.remove(r.challengeToken());return ResponseEntity.ok(Map.of("token",jwt.issue(u.username,u.organization,u.role)));
 }
 @PostMapping("/2fa/setup")
 ResponseEntity<?> setup(org.springframework.security.core.Authentication auth){
  DmsUser u=users.findByUsername(auth.getName()).orElseThrow();
  GoogleAuthenticatorKey k=ga.createCredentials();u.totpSecret=k.getKey();u.totpEnabled=false;users.save(u);
  return ResponseEntity.ok(Map.of("secret",k.getKey(),"otpauthUri","otpauth://totp/SecureDMS:"+u.username+"?secret="+k.getKey()+"&issuer=SecureDMS"));
 }
 @PostMapping("/2fa/enable")
 ResponseEntity<?> enable(org.springframework.security.core.Authentication auth,@RequestBody Code body){
  DmsUser u=users.findByUsername(auth.getName()).orElseThrow();
  try {if(u.totpSecret==null||!ga.authorize(u.totpSecret,Integer.parseInt(body.code())))return ResponseEntity.status(400).body(Map.of("error","Invalid code"));}
  catch(Exception e){return ResponseEntity.badRequest().body(Map.of("error","Invalid code"));}
  u.totpEnabled=true;users.save(u);return ResponseEntity.ok(Map.of("enabled",true));
 }
}
