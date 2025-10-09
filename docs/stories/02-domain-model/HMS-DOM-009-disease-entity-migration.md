# HMS-DOM-009: Disease Entity Migration

## Story Information
- **Story ID:** HMS-DOM-009
- **Title:** Migrate Disease Entity from Hibernate 4 to Spring Data JPA
- **Module:** Clinical Management
- **Phase:** 2 (Domain Model Migration)
- **Priority:** High
- **Estimated Effort:** 2 hours
- **Dependencies:** HMS-DOM-002 (Patient), HMS-DOM-003 (Doctor)

## Description
Migrate disease tracking entity for recording patient diagnoses by doctors with treatment notes and diagnosis dates.

## Current State
```java
@Entity
@Table(name = "Diseases")
public class Disease implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "dieseaseId")
    private Integer dieseaseId;  // Typo: "diesease"
    
    private String dieseaseName;
    private String dieseaseType;
    private Date joinDate;
    
    @OneToOne(fetch = FetchType.EAGER, targetEntity = Patient.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "patient_id")
    private Patient patient;
    
    @OneToOne(fetch = FetchType.EAGER, targetEntity = Doctor.class, cascade = CascadeType.ALL)
    @JoinColumn(name = "doctor_id")
    private Doctor doctor;
}
```

## Target State
```java
@Entity
@Table(name = "patient_diagnosis", indexes = {
    @Index(name = "idx_diagnosis_patient", columnList = "patient_id"),
    @Index(name = "idx_diagnosis_doctor", columnList = "doctor_id"),
    @Index(name = "idx_diagnosis_date", columnList = "diagnosis_date")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PatientDiagnosis {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    @NotNull
    private Patient patient;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    @NotNull
    private Doctor doctor;
    
    @NotBlank(message = "Disease name is required")
    @Size(max = 200)
    @Column(name = "disease_name", nullable = false, length = 200)
    private String diseaseName;
    
    @NotBlank(message = "Disease type is required")
    @Size(max = 100)
    @Column(name = "disease_category", nullable = false, length = 100)
    private String diseaseCategory;
    
    @NotNull
    @Column(name = "diagnosis_date", nullable = false)
    private LocalDate diagnosisDate;
    
    @Size(max = 2000)
    @Column(name = "symptoms", length = 2000)
    private String symptoms;
    
    @Size(max = 2000)
    @Column(name = "treatment_plan", length = 2000)
    private String treatmentPlan;
    
    @Size(max = 1000)
    @Column(name = "notes", length = 1000)
    private String notes;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "severity", length = 20)
    private DiseaseSeverity severity;
    
    @Column(name = "is_chronic", nullable = false)
    @Builder.Default
    private Boolean isChronic = false;
    
    @CreatedDate
    @Column(name = "created_date", nullable = false, updatable = false)
    private LocalDateTime createdDate;
    
    @Column(name = "deleted", nullable = false)
    @Builder.Default
    private Boolean deleted = false;
}

enum DiseaseSeverity {
    MILD, MODERATE, SEVERE, CRITICAL
}
```

## Acceptance Criteria
1. Renamed to PatientDiagnosis (more accurate)
2. Fixed typo "diesease" → "disease"
3. Relationships changed to @ManyToOne (patient/doctor can have multiple diagnoses)
4. Added severity enum, chronic flag, symptoms, treatment plan
5. diagnosis_date uses LocalDate
6. Proper indexes for querying

## Business Rules
1. Patient can have multiple diagnoses over time
2. Doctor records diagnosis they made
3. Diagnosis date cannot be in future
4. Treatment plan should be documented
5. Chronic conditions flagged for ongoing care

## Database Migration
```sql
-- V2_9__migrate_disease_table.sql
ALTER TABLE Diseases RENAME TO patient_diagnosis;
ALTER TABLE patient_diagnosis
    CHANGE COLUMN dieseaseId id BIGINT AUTO_INCREMENT,
    CHANGE COLUMN dieseaseName disease_name VARCHAR(200) NOT NULL,
    CHANGE COLUMN dieseaseType disease_category VARCHAR(100) NOT NULL,
    CHANGE COLUMN joinDate diagnosis_date DATE NOT NULL,
    ADD COLUMN symptoms VARCHAR(2000) DEFAULT NULL,
    ADD COLUMN treatment_plan VARCHAR(2000) DEFAULT NULL,
    ADD COLUMN notes VARCHAR(1000) DEFAULT NULL,
    ADD COLUMN severity VARCHAR(20) DEFAULT 'MODERATE',
    ADD COLUMN is_chronic BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN created_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_diagnosis_patient ON patient_diagnosis(patient_id);
CREATE INDEX idx_diagnosis_doctor ON patient_diagnosis(doctor_id);
CREATE INDEX idx_diagnosis_date ON patient_diagnosis(diagnosis_date);
```

## Definition of Done
- [ ] PatientDiagnosis entity created
- [ ] DiseaseSeverity enum created
- [ ] Typo fixed in all references
- [ ] Database migration tested
- [ ] DTOs created
- [ ] Unit tests passing
