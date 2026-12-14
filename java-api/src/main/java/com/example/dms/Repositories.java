package com.example.dms;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
interface UserRepository extends JpaRepository<DmsUser,Long> {
 Optional<DmsUser> findByUsername(String username);
}
interface DocumentRepository extends JpaRepository<DocumentRecord,Long> {
 List<DocumentRecord> findByOrganizationOrderByCreatedAtDesc(String organization);
 Optional<DocumentRecord> findByIdAndOrganization(Long id,String organization);
}
interface AuditRepository extends JpaRepository<AuditEvent,Long> {}
