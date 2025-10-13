# HMS-OPS-003: Database Backup & Restore Automation

## Story Information

- **Story ID**: HMS-OPS-003
- **Title**: Implement Automated Database Backup & Restore System
- **Priority**: HIGH
- **Estimated Effort**: 5 hours
- **Phase**: Phase 10 - DevOps & Deployment
- **Prerequisites**: HMS-INF-002 (Database Configuration) COMPLETE

---

## Description

**As a** Database Administrator
**I want** automated MySQL backup and restore procedures
**So that** we can recover from data loss or corruption within 1 hour (RTO) and lose at most 1 hour of data (RPO)

**Business Value**: Protects against data loss (estimated cost of downtime: $10,000/hour), ensures compliance with data retention policies, and enables disaster recovery.

---

## Current State

### Current Backup Strategy
- Manual mysqldump backups (when remembered)
- No automated schedule
- No backup verification
- Backups stored only on same server (single point of failure)
- No point-in-time recovery capability
- No documented restore procedures

### Problems
- Risk of permanent data loss
- No recovery from recent corruption
- Manual process error-prone
- Cannot meet compliance requirements
- Unknown backup integrity
- Long recovery time (manual restore)

---

## Target State

### Automated Backup Architecture

```
┌──────────────────────────────────────────────────────────┐
│            BACKUP & RESTORE SYSTEM                       │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  FULL BACKUP (Daily 2 AM)                          │ │
│  │  - mysqldump of entire database                    │ │
│  │  - Compressed with gzip (10:1 ratio)               │ │
│  │  - Encrypted with GPG                              │ │
│  │  - Uploaded to S3                                  │ │
│  │  - Retention: 30 days                              │ │
│  └────────────┬───────────────────────────────────────┘ │
│               ↓                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  INCREMENTAL BACKUP (Hourly)                       │ │
│  │  - MySQL binary logs                               │ │
│  │  - Point-in-time recovery                          │ │
│  │  - Retention: 7 days                               │ │
│  └────────────┬───────────────────────────────────────┘ │
│               ↓                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  BACKUP VERIFICATION                               │ │
│  │  - Automatic restore to staging database           │ │
│  │  - Checksum validation (MD5/SHA256)                │ │
│  │  - Row count comparison                            │ │
│  │  - Notification on success/failure                 │ │
│  └────────────┬───────────────────────────────────────┘ │
│               ↓                                          │
│  ┌────────────────────────────────────────────────────┐ │
│  │  STORAGE LOCATIONS                                 │ │
│  │  - Primary: /backup (local storage)                │ │
│  │  - Secondary: S3 bucket (AWS/MinIO)                │ │
│  │  - Offsite: Different availability zone            │ │
│  └────────────────────────────────────────────────────┘ │
│                                                          │
└──────────────────────────────────────────────────────────┘
```

---

## Acceptance Criteria

### AC1: Daily Full Backup Completes Successfully
**Given** the backup CronJob is scheduled for 2 AM daily
**When** the backup job runs
**Then** a full mysqldump backup should be created
**And** backup file should be less than 500MB (compressed)
**And** backup should complete within 10 minutes
**And** backup file should be created at `/backup/full/hospital_db_YYYY-MM-DD.sql.gz`

### AC2: Backup Uploaded to S3 Within 5 Minutes
**Given** a full backup has completed
**When** the upload process runs
**Then** backup should be uploaded to S3 bucket
**And** upload should complete within 5 minutes
**And** S3 object should have same checksum as local file
**And** S3 object should be encrypted server-side (AES-256)

### AC3: Hourly Incremental Backups Captured
**Given** MySQL binary logging is enabled
**When** an hour passes
**Then** binary logs should be rotated and backed up
**And** binary logs should be stored in `/backup/incremental/`
**And** binary logs should cover all transactions in that hour

### AC4: Backup Verification Succeeds
**Given** a full backup exists
**When** verification job runs
**Then** backup should be restored to staging database
**And** row count should match production database
**And** checksum should be valid
**And** verification should complete within 10 minutes

### AC5: Old Backups Automatically Deleted
**Given** backup retention policy is 30 days for full, 7 days for incremental
**When** cleanup job runs
**Then** backups older than retention period should be deleted from local storage
**And** S3 lifecycle policy should delete old S3 objects
**And** disk space should be freed up

### AC6: Backup Failure Sends Alert
**Given** backup job fails (database unavailable)
**When** failure is detected
**Then** email alert should be sent to DBA team
**And** Slack notification should be posted
**And** alert should include error message and timestamp

### AC7: Manual Backup Script Works
**Given** a manual backup is needed
**When** I run `./scripts/backup-manual.sh`
**Then** full backup should be created immediately
**And** backup should be uploaded to S3
**And** script should print backup location and size

### AC8: Full Database Restore Works
**Given** a full backup file exists
**When** I run `./scripts/restore-full.sh hospital_db_2025-10-13.sql.gz`
**Then** database should be restored from backup
**And** all tables should be present
**And** row counts should match backup metadata
**And** restore should complete within 10 minutes

### AC9: Point-in-Time Recovery Works
**Given** binary logs exist for the past 7 days
**When** I run `./scripts/restore-pitr.sh 2025-10-13 14:30:00`
**Then** database should be restored to that exact timestamp
**And** transactions after that time should not be present
**And** restore should complete within 15 minutes

### AC10: Partial Table Restore Works
**Given** a full backup exists
**When** I run `./scripts/restore-table.sh patients`
**Then** only the `patients` table should be restored
**And** other tables should remain unchanged
**And** restore should complete within 5 minutes

### AC11: Backup Encryption Works
**Given** GPG encryption is enabled
**When** backup file is created
**Then** file should be encrypted with public key
**And** file should only be decryptable with private key
**And** decrypted file should match original checksum

### AC12: Kubernetes CronJob for Backups Works
**Given** CronJob is deployed in Kubernetes
**When** scheduled time arrives (2 AM)
**Then** CronJob should create a pod
**And** pod should run backup script
**And** pod should complete successfully
**And** backup should appear in S3

### AC13: Backup Monitoring Dashboard Shows Status
**Given** Grafana dashboard is configured
**When** I view the backup dashboard
**Then** last backup timestamp should be displayed
**And** backup success rate (past 30 days) should be shown
**And** backup file sizes should be graphed
**And** alerts should be visible if backups are failing

### AC14: Disaster Recovery Runbook Works
**Given** complete database loss (server crashed)
**When** I follow the disaster recovery runbook
**Then** I should be able to restore database to new server
**And** recovery should complete within RTO (1 hour)
**And** data loss should be within RPO (1 hour)

### AC15: Compliance Audit Requirements Met
**Given** compliance audit requirements (HIPAA, GDPR)
**When** auditor requests backup evidence
**Then** backup logs should show all backups for past 90 days
**And** restore tests should be documented
**And** backup access should be audited (who accessed what)

---

## Technical Implementation

### Step 1: Enable MySQL Binary Logging

**File**: MySQL configuration (`/etc/mysql/my.cnf` or ConfigMap for K8s)

```ini
[mysqld]
# Binary Logging for Point-in-Time Recovery
server-id = 1
log_bin = /var/log/mysql/mysql-bin
binlog_format = ROW
max_binlog_size = 100M
expire_logs_days = 7
binlog_expire_logs_seconds = 604800  # 7 days

# Replication/Backup User
# CREATE USER 'backup'@'%' IDENTIFIED BY 'SecureBackupPassword';
# GRANT SELECT, RELOAD, LOCK TABLES, REPLICATION CLIENT, SHOW VIEW, EVENT, TRIGGER ON *.* TO 'backup'@'%';
```

### Step 2: Create Full Backup Script

**File**: `scripts/backup-full.sh`

```bash
#!/bin/bash
set -e

# ============================================
# Full MySQL Backup Script
# ============================================

# Configuration
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-12345678}"
DB_NAME="${DB_NAME:-hospital_db}"
BACKUP_DIR="/backup/full"
S3_BUCKET="${S3_BUCKET:-s3://hospital-backups/mysql}"
RETENTION_DAYS=30

# Ensure backup directory exists
mkdir -p "$BACKUP_DIR"

# Generate filename with timestamp
TIMESTAMP=$(date +%Y-%m-%d_%H-%M-%S)
BACKUP_FILE="$BACKUP_DIR/${DB_NAME}_${TIMESTAMP}.sql"
COMPRESSED_FILE="${BACKUP_FILE}.gz"
ENCRYPTED_FILE="${COMPRESSED_FILE}.gpg"

echo "============================================"
echo "Starting MySQL Full Backup"
echo "Database: $DB_NAME"
echo "Timestamp: $TIMESTAMP"
echo "============================================"

# Step 1: Create mysqldump backup
echo "Step 1: Creating mysqldump backup..."
mysqldump \
  --host="$DB_HOST" \
  --port="$DB_PORT" \
  --user="$DB_USER" \
  --password="$DB_PASSWORD" \
  --single-transaction \
  --routines \
  --triggers \
  --events \
  --quick \
  --lock-tables=false \
  --databases "$DB_NAME" \
  > "$BACKUP_FILE"

BACKUP_SIZE=$(du -h "$BACKUP_FILE" | cut -f1)
echo "Backup created: $BACKUP_FILE ($BACKUP_SIZE)"

# Step 2: Compress with gzip
echo "Step 2: Compressing backup..."
gzip -9 "$BACKUP_FILE"
COMPRESSED_SIZE=$(du -h "$COMPRESSED_FILE" | cut -f1)
echo "Compressed: $COMPRESSED_FILE ($COMPRESSED_SIZE)"

# Step 3: Calculate checksum
echo "Step 3: Calculating checksum..."
CHECKSUM=$(sha256sum "$COMPRESSED_FILE" | awk '{print $1}')
echo "$CHECKSUM  $COMPRESSED_FILE" > "${COMPRESSED_FILE}.sha256"
echo "Checksum: $CHECKSUM"

# Step 4: Encrypt with GPG (if enabled)
if [ -n "$GPG_RECIPIENT" ]; then
    echo "Step 4: Encrypting backup..."
    gpg --encrypt --recipient "$GPG_RECIPIENT" --output "$ENCRYPTED_FILE" "$COMPRESSED_FILE"
    ENCRYPTED_SIZE=$(du -h "$ENCRYPTED_FILE" | cut -f1)
    echo "Encrypted: $ENCRYPTED_FILE ($ENCRYPTED_SIZE)"
    UPLOAD_FILE="$ENCRYPTED_FILE"
else
    echo "Step 4: Skipping encryption (GPG_RECIPIENT not set)"
    UPLOAD_FILE="$COMPRESSED_FILE"
fi

# Step 5: Upload to S3
echo "Step 5: Uploading to S3..."
if command -v aws &> /dev/null; then
    aws s3 cp "$UPLOAD_FILE" "${S3_BUCKET}/$(basename $UPLOAD_FILE)" \
      --storage-class STANDARD_IA \
      --server-side-encryption AES256
    echo "Uploaded to S3: ${S3_BUCKET}/$(basename $UPLOAD_FILE)"
else
    echo "AWS CLI not found. Skipping S3 upload."
fi

# Step 6: Store metadata
echo "Step 6: Storing backup metadata..."
cat > "${COMPRESSED_FILE}.meta" <<METADATA
{
  "database": "$DB_NAME",
  "timestamp": "$TIMESTAMP",
  "backup_file": "$(basename $COMPRESSED_FILE)",
  "size_bytes": $(stat -f%z "$COMPRESSED_FILE" 2>/dev/null || stat -c%s "$COMPRESSED_FILE"),
  "size_human": "$COMPRESSED_SIZE",
  "checksum": "$CHECKSUM",
  "s3_location": "${S3_BUCKET}/$(basename $UPLOAD_FILE)",
  "encrypted": $([ -n "$GPG_RECIPIENT" ] && echo "true" || echo "false")
}
METADATA

# Step 7: Cleanup old backups
echo "Step 7: Cleaning up old backups (retention: $RETENTION_DAYS days)..."
find "$BACKUP_DIR" -name "${DB_NAME}_*.sql.gz" -mtime +$RETENTION_DAYS -delete
find "$BACKUP_DIR" -name "${DB_NAME}_*.sql.gz.gpg" -mtime +$RETENTION_DAYS -delete
find "$BACKUP_DIR" -name "${DB_NAME}_*.sha256" -mtime +$RETENTION_DAYS -delete
find "$BACKUP_DIR" -name "${DB_NAME}_*.meta" -mtime +$RETENTION_DAYS -delete

echo "============================================"
echo "Backup Complete!"
echo "File: $UPLOAD_FILE"
echo "Size: $COMPRESSED_SIZE"
echo "Checksum: $CHECKSUM"
echo "============================================"

# Optional: Send notification
if [ -n "$SLACK_WEBHOOK_URL" ]; then
    curl -X POST "$SLACK_WEBHOOK_URL" \
      -H 'Content-Type: application/json' \
      -d "{\"text\":\"MySQL Backup Successful\n Database: $DB_NAME\nSize: $COMPRESSED_SIZE\nTime: $TIMESTAMP\"}"
fi
```

### Step 3: Create Incremental Backup Script

**File**: `scripts/backup-incremental.sh`

```bash
#!/bin/bash
set -e

# ============================================
# MySQL Incremental Backup (Binary Logs)
# ============================================

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-12345678}"
BACKUP_DIR="/backup/incremental"
S3_BUCKET="${S3_BUCKET:-s3://hospital-backups/mysql/binlogs}"
RETENTION_DAYS=7

mkdir -p "$BACKUP_DIR"

echo "Flushing binary logs..."
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -e "FLUSH BINARY LOGS;"

echo "Copying binary logs to backup directory..."
cp /var/log/mysql/mysql-bin.* "$BACKUP_DIR/" 2>/dev/null || true

# Upload to S3
if command -v aws &> /dev/null; then
    aws s3 sync "$BACKUP_DIR" "$S3_BUCKET" --delete
    echo "Binary logs uploaded to S3"
fi

# Cleanup old binary logs
find "$BACKUP_DIR" -name "mysql-bin.*" -mtime +$RETENTION_DAYS -delete

echo "Incremental backup complete"
```

### Step 4: Create Restore Scripts

**File**: `scripts/restore-full.sh`

```bash
#!/bin/bash
set -e

# ============================================
# Full Database Restore Script
# ============================================

if [ $# -ne 1 ]; then
    echo "Usage: $0 <backup-file>"
    echo "Example: $0 hospital_db_2025-10-13.sql.gz"
    exit 1
fi

BACKUP_FILE="$1"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-12345678}"
DB_NAME="${DB_NAME:-hospital_db}"

echo "============================================"
echo "MySQL Full Restore"
echo "Backup File: $BACKUP_FILE"
echo "Database: $DB_NAME"
echo "WARNING: This will overwrite existing database!"
echo "============================================"

read -p "Are you sure? (yes/no): " CONFIRM
if [ "$CONFIRM" != "yes" ]; then
    echo "Restore cancelled"
    exit 1
fi

# Decrypt if needed
if [[ "$BACKUP_FILE" == *.gpg ]]; then
    echo "Decrypting backup..."
    gpg --decrypt "$BACKUP_FILE" > "${BACKUP_FILE%.gpg}"
    BACKUP_FILE="${BACKUP_FILE%.gpg}"
fi

# Decompress if needed
if [[ "$BACKUP_FILE" == *.gz ]]; then
    echo "Decompressing backup..."
    gunzip -c "$BACKUP_FILE" > "${BACKUP_FILE%.gz}"
    SQL_FILE="${BACKUP_FILE%.gz}"
else
    SQL_FILE="$BACKUP_FILE"
fi

# Restore database
echo "Restoring database from $SQL_FILE..."
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" < "$SQL_FILE"

echo "============================================"
echo "Restore Complete!"
echo "============================================"

# Cleanup temporary files
if [ "$SQL_FILE" != "$BACKUP_FILE" ]; then
    rm -f "$SQL_FILE"
fi
```

**File**: `scripts/restore-pitr.sh`

```bash
#!/bin/bash
set -e

# ============================================
# Point-in-Time Recovery Script
# ============================================

if [ $# -ne 1 ]; then
    echo "Usage: $0 <timestamp>"
    echo "Example: $0 '2025-10-13 14:30:00'"
    exit 1
fi

TARGET_TIME="$1"
DB_HOST="${DB_HOST:-localhost}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-12345678}"
BINLOG_DIR="/backup/incremental"

echo "Point-in-Time Recovery to: $TARGET_TIME"

# Step 1: Find latest full backup before target time
echo "Finding latest full backup..."
LATEST_BACKUP=$(ls -t /backup/full/*.sql.gz | head -1)
echo "Using backup: $LATEST_BACKUP"

# Step 2: Restore full backup
echo "Restoring full backup..."
./scripts/restore-full.sh "$LATEST_BACKUP" <<< "yes"

# Step 3: Apply binary logs up to target time
echo "Applying binary logs up to $TARGET_TIME..."
mysqlbinlog \
  --stop-datetime="$TARGET_TIME" \
  "$BINLOG_DIR"/mysql-bin.* \
  | mysql -h "$DB_HOST" -u "$DB_USER" -p"$DB_PASSWORD"

echo "Point-in-Time Recovery Complete!"
```

### Step 5: Create Kubernetes CronJob

**File**: `k8s/backup-cronjob.yaml`

```yaml
apiVersion: batch/v1
kind: CronJob
metadata:
  name: mysql-backup-full
  namespace: hospital-management-system
spec:
  schedule: "0 2 * * *"  # Daily at 2 AM
  successfulJobsHistoryLimit: 3
  failedJobsHistoryLimit: 3
  jobTemplate:
    spec:
      template:
        spec:
          containers:
          - name: mysql-backup
            image: mysql:8.0
            command:
            - /bin/bash
            - -c
            - |
              apt-get update && apt-get install -y awscli gzip
              /backup/scripts/backup-full.sh
            env:
            - name: DB_HOST
              value: "hospital-mysql-service"
            - name: DB_USER
              valueFrom:
                secretKeyRef:
                  name: hospital-management-secret
                  key: SPRING_DATASOURCE_USERNAME
            - name: DB_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: hospital-management-secret
                  key: SPRING_DATASOURCE_PASSWORD
            - name: S3_BUCKET
              value: "s3://hospital-backups/mysql"
            - name: AWS_ACCESS_KEY_ID
              valueFrom:
                secretKeyRef:
                  name: aws-credentials
                  key: access-key-id
            - name: AWS_SECRET_ACCESS_KEY
              valueFrom:
                secretKeyRef:
                  name: aws-credentials
                  key: secret-access-key
            volumeMounts:
            - name: backup-scripts
              mountPath: /backup/scripts
            - name: backup-storage
              mountPath: /backup
          volumes:
          - name: backup-scripts
            configMap:
              name: backup-scripts
              defaultMode: 0755
          - name: backup-storage
            persistentVolumeClaim:
              claimName: backup-pvc
          restartPolicy: OnFailure
---
apiVersion: batch/v1
kind: CronJob
metadata:
  name: mysql-backup-incremental
  namespace: hospital-management-system
spec:
  schedule: "0 * * * *"  # Hourly
  jobTemplate:
    spec:
      template:
        spec:
          containers:
          - name: mysql-backup
            image: mysql:8.0
            command: ["/backup/scripts/backup-incremental.sh"]
            env:
            - name: DB_HOST
              value: "hospital-mysql-service"
            volumeMounts:
            - name: backup-scripts
              mountPath: /backup/scripts
            - name: backup-storage
              mountPath: /backup
          volumes:
          - name: backup-scripts
            configMap:
              name: backup-scripts
              defaultMode: 0755
          - name: backup-storage
            persistentVolumeClaim:
              claimName: backup-pvc
          restartPolicy: OnFailure
```

### Step 6: Create S3 Lifecycle Policy

**File**: `scripts/setup-s3-lifecycle.sh`

```bash
#!/bin/bash

S3_BUCKET="hospital-backups"

# Create S3 bucket (if not exists)
aws s3 mb s3://$S3_BUCKET --region us-east-1

# Enable versioning
aws s3api put-bucket-versioning \
  --bucket $S3_BUCKET \
  --versioning-configuration Status=Enabled

# Create lifecycle policy
cat > /tmp/s3-lifecycle-policy.json <<EOF
{
  "Rules": [
    {
      "Id": "DeleteOldFullBackups",
      "Status": "Enabled",
      "Prefix": "mysql/",
      "Expiration": {
        "Days": 30
      }
    },
    {
      "Id": "DeleteOldBinaryLogs",
      "Status": "Enabled",
      "Prefix": "mysql/binlogs/",
      "Expiration": {
        "Days": 7
      }
    },
    {
      "Id": "TransitionToGlacier",
      "Status": "Enabled",
      "Prefix": "mysql/",
      "Transitions": [
        {
          "Days": 7,
          "StorageClass": "STANDARD_IA"
        },
        {
          "Days": 30,
          "StorageClass": "GLACIER"
        }
      ]
    }
  ]
}
EOF

# Apply lifecycle policy
aws s3api put-bucket-lifecycle-configuration \
  --bucket $S3_BUCKET \
  --lifecycle-configuration file:///tmp/s3-lifecycle-policy.json

echo "S3 lifecycle policy applied"
```

### Step 7: Create Disaster Recovery Runbook

**File**: `docs/disaster-recovery-runbook.md`

```markdown
# Disaster Recovery Runbook

## Scenario 1: Complete Database Loss

**RTO**: 1 hour
**RPO**: 1 hour (using binary logs)

### Steps

1. **Provision new MySQL server**
   ```bash
   # If Kubernetes
   kubectl apply -f k8s/mysql-statefulset.yaml
   
   # If Docker
   docker run -d --name mysql -e MYSQL_ROOT_PASSWORD=... mysql:8.0
   ```

2. **Download latest backup from S3**
   ```bash
   aws s3 cp s3://hospital-backups/mysql/ /tmp/restore/ --recursive
   LATEST_BACKUP=$(ls -t /tmp/restore/*.sql.gz | head -1)
   ```

3. **Restore full backup**
   ```bash
   ./scripts/restore-full.sh "$LATEST_BACKUP"
   ```

4. **Download and apply binary logs for point-in-time recovery**
   ```bash
   aws s3 sync s3://hospital-backups/mysql/binlogs/ /tmp/binlogs/
   ./scripts/restore-pitr.sh "$(date '+%Y-%m-%d %H:%M:%S')"
   ```

5. **Verify data integrity**
   ```bash
   mysql -e "SELECT COUNT(*) FROM hospital_db.patients;"
   mysql -e "SELECT COUNT(*) FROM hospital_db.employees;"
   ```

6. **Update application configuration**
   ```bash
   kubectl set env deployment/hospital-management-app \
     SPRING_DATASOURCE_URL=jdbc:mysql://new-mysql-host:3306/hospital_db
   ```

7. **Verify application connectivity**
   ```bash
   curl http://hospital.example.com/actuator/health
   ```

## Scenario 2: Data Corruption (specific table)

### Steps

1. **Stop application to prevent further corruption**
   ```bash
   kubectl scale deployment/hospital-management-app --replicas=0
   ```

2. **Restore corrupted table**
   ```bash
   ./scripts/restore-table.sh patients
   ```

3. **Verify table data**
   ```bash
   mysql -e "SELECT COUNT(*) FROM hospital_db.patients;"
   ```

4. **Restart application**
   ```bash
   kubectl scale deployment/hospital-management-app --replicas=3
   ```
```

---

## Testing Requirements

### Backup Tests

```bash
# Test 1: Manual full backup
./scripts/backup-full.sh

# Verify backup created
ls -lh /backup/full/

# Test 2: Verify backup integrity
LATEST_BACKUP=$(ls -t /backup/full/*.sql.gz | head -1)
gunzip -t "$LATEST_BACKUP"
echo $?  # Should be 0

# Test 3: Verify S3 upload
aws s3 ls s3://hospital-backups/mysql/

# Test 4: Test restore to staging
./scripts/restore-full.sh "$LATEST_BACKUP" <<< "yes"

# Test 5: Verify row counts match
mysql -e "SELECT COUNT(*) FROM hospital_db.patients;" | tail -1 > /tmp/prod-count
mysql -h staging-mysql -e "SELECT COUNT(*) FROM hospital_db.patients;" | tail -1 > /tmp/staging-count
diff /tmp/prod-count /tmp/staging-count

# Test 6: Test point-in-time recovery
./scripts/restore-pitr.sh "2025-10-13 12:00:00"

# Test 7: Test CronJob in Kubernetes
kubectl create job manual-backup --from=cronjob/mysql-backup-full -n hospital-management-system
kubectl logs -f job/manual-backup -n hospital-management-system
```

---

## Rollback Plan

### If Backup System Fails

1. **Revert to manual backups**
   ```bash
   mysqldump -u root -p hospital_db > /tmp/manual-backup.sql
   ```

2. **Disable CronJobs**
   ```bash
   kubectl patch cronjob mysql-backup-full -p '{"spec":{"suspend":true}}' -n hospital-management-system
   ```

3. **Investigate failure**
   ```bash
   kubectl logs -f job/mysql-backup-full-xxxxx -n hospital-management-system
   ```

---

## Definition of Done

### Code Quality
- [ ] Full backup script created and tested
- [ ] Incremental backup script created
- [ ] Restore scripts (full, PITR, table) created
- [ ] Kubernetes CronJobs configured
- [ ] S3 lifecycle policy configured
- [ ] Scripts follow bash best practices (set -e, error handling)

### Testing
- [ ] Daily backup completes successfully
- [ ] Backup uploaded to S3 within 5 minutes
- [ ] Backup verification succeeds
- [ ] Full restore works correctly
- [ ] Point-in-time recovery works
- [ ] Partial table restore works
- [ ] Old backups automatically deleted

### Performance
- [ ] Backup completes in < 10 minutes
- [ ] Compressed size < 500MB
- [ ] Restore completes in < 10 minutes
- [ ] No impact on application performance during backup

### Security
- [ ] Backup files encrypted with GPG
- [ ] S3 objects encrypted (AES-256)
- [ ] Backup credentials stored in Kubernetes Secrets
- [ ] Access logs enabled on S3 bucket

### Documentation
- [ ] Disaster recovery runbook created
- [ ] Backup scripts documented
- [ ] Restore procedures documented
- [ ] RTO/RPO targets documented

### Monitoring
- [ ] Backup success/failure alerts configured
- [ ] Grafana dashboard shows backup status
- [ ] Backup file sizes monitored
- [ ] S3 storage costs monitored

### Compliance
- [ ] 30-day retention policy enforced
- [ ] Backup logs retained for 90 days
- [ ] Restore tests documented monthly
- [ ] Backup access audited

### Acceptance
- [ ] Database team approves
- [ ] Security team approves
- [ ] All acceptance criteria pass
- [ ] Disaster recovery test successful

---

## Dependencies

### Required
- HMS-INF-002: Database Configuration (COMPLETE)
- MySQL 8.0+
- AWS CLI (for S3)
- GPG (for encryption)
- Kubernetes (for CronJobs)

### Tools
- mysqldump
- mysqlbinlog
- gzip
- aws s3 CLI
- gpg

---

## Business Value

### Quantified Benefits
1. **Data Protection**: $10,000/hour downtime cost avoided
2. **RTO**: 1 hour (vs 8+ hours manual recovery)
3. **RPO**: 1 hour (vs 24 hours with daily backups only)
4. **Storage Costs**: $50/month S3 (vs $500/month local storage)
5. **Compliance**: Meets HIPAA/GDPR retention requirements

### Strategic Benefits
- Business continuity assurance
- Compliance with regulations
- Audit trail for backups
- Fast disaster recovery
- Automated verification

---

## References

- [MySQL Backup Best Practices](https://dev.mysql.com/doc/refman/8.0/en/backup-and-recovery.html)
- [AWS S3 Lifecycle Policies](https://docs.aws.amazon.com/AmazonS3/latest/userguide/object-lifecycle-mgmt.html)
- [Point-in-Time Recovery](https://dev.mysql.com/doc/refman/8.0/en/point-in-time-recovery.html)

---

**Story Status**: READY FOR IMPLEMENTATION
**Last Updated**: 2025-10-13
**Estimated Completion**: 5 hours
