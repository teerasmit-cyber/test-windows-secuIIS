package com.example.dms;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

@RestController
class DocumentController {
 private final DocumentRepository docs; private final AuditRepository audit; private final Path root;
 private final long maxBytes;
 DocumentController(DocumentRepository d,AuditRepository a,@Value("${app.storage}") String storage,@Value("${app.max-upload-mb}") long maxMb) throws Exception {
  docs=d;audit=a;root=Paths.get(storage).toAbsolutePath().normalize();maxBytes=maxMb*1024*1024;Files.createDirectories(root);
 }
 private String org(Authentication a){return String.valueOf(a.getDetails());}
 private void log(Authentication a,String action,String type,String id,HttpServletRequest req){
  AuditEvent e=new AuditEvent();e.actor=a.getName();e.action=action;e.objectType=type;e.objectId=id;e.remoteAddress=req.getRemoteAddr();audit.save(e);
 }
 @PostMapping(value="/api/documents",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 ResponseEntity<?> upload(@RequestPart("file") MultipartFile file,Authentication auth,HttpServletRequest req)throws Exception{
  if(file.isEmpty()||file.getSize()>maxBytes)return ResponseEntity.badRequest().body(Map.of("error","Empty file or file too large"));
  String name=Paths.get(Objects.requireNonNullElse(file.getOriginalFilename(),"upload.bin")).getFileName().toString();
  String type=Objects.requireNonNullElse(file.getContentType(),"application/octet-stream");
  Set<String> allowed=Set.of("application/pdf","image/jpeg","image/png");
  if(!allowed.contains(type))return ResponseEntity.status(415).body(Map.of("error","Only PDF, JPEG and PNG are accepted"));
  byte[] bytes=file.getBytes();String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  String stored=UUID.randomUUID().toString();Path target=root.resolve(stored).normalize();
  if(!target.startsWith(root))return ResponseEntity.badRequest().build();
  Files.write(target,bytes,StandardOpenOption.CREATE_NEW);
  DocumentRecord d=new DocumentRecord();d.originalName=name;d.storedName=stored;d.contentType=type;d.size=bytes.length;d.sha256=hash;d.owner=auth.getName();d.organization=org(auth);
  docs.save(d);log(auth,"UPLOAD","DOCUMENT",String.valueOf(d.id),req);
  return ResponseEntity.status(201).body(Map.of("id",d.id,"name",name,"size",d.size,"sha256",hash,"createdAt",d.createdAt));
 }
 @GetMapping("/api/documents")
 List<Map<String,Object>> list(Authentication auth){
  return docs.findByOrganizationOrderByCreatedAtDesc(org(auth)).stream().map(d->Map.<String,Object>of("id",d.id,"name",d.originalName,"contentType",d.contentType,"size",d.size,"sha256",d.sha256,"owner",d.owner,"createdAt",d.createdAt)).toList();
 }
 @GetMapping("/api/documents/{id}/download")
 ResponseEntity<Resource> download(@PathVariable Long id,Authentication auth,HttpServletRequest req)throws Exception{
  DocumentRecord d=docs.findByIdAndOrganization(id,org(auth)).orElseThrow();
  Path p=root.resolve(d.storedName).normalize();if(!p.startsWith(root)||!Files.exists(p))return ResponseEntity.notFound().build();
  log(auth,"DOWNLOAD","DOCUMENT",String.valueOf(id),req);
  return ResponseEntity.ok().contentType(MediaType.parseMediaType(d.contentType))
   .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.originalName).build().toString())
   .body(new FileSystemResource(p));
 }
 @GetMapping("/api/audit")
 List<AuditEvent> audit(Authentication auth){return audit.findAll().stream().filter(e->e.actor.equals(auth.getName())).toList();}
}
