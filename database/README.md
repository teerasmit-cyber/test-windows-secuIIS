The Java application currently uses JPA schema generation (`ddl-auto: update`) for
the initial MVP. For controlled releases, replace this with versioned Flyway
migrations and set `ddl-auto: validate`. Core tables are `dms_users`, `documents`,
and `audit_events`. Add normalized organization, department, role-permission,
document-version, certificate-registry, signature-record, and recovery-code tables
before production rollout.
