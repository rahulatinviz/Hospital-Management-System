package com.hospital.module.room.entity;

import com.hospital.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Room Entity - Represents hospital rooms with bed availability
 */
@Entity
@Table(
    name = "room",
    indexes = {
        @Index(name = "idx_room_number", columnList = "room_number", unique = true),
        @Index(name = "idx_room_type", columnList = "room_type_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "roomType")
@EqualsAndHashCode(of = "id", callSuper = false)
public class Room extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Room number is required")
    @Column(name = "room_number", nullable = false, unique = true)
    private Integer roomNumber;

    @NotNull(message = "Number of beds is required")
    @Min(value = 1, message = "Number of beds must be at least 1")
    @Column(name = "number_of_beds", nullable = false)
    private Integer numberOfBeds;

    @NotNull(message = "Number of available beds is required")
    @Min(value = 0, message = "Number of available beds cannot be negative")
    @Column(name = "number_of_available_beds", nullable = false)
    private Integer numberOfAvailableBeds;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_type_id", nullable = false)
    @NotNull(message = "Room type is required")
    private RoomType roomType;

    // Business logic method to check bed availability
    public boolean hasBedAvailable() {
        return numberOfAvailableBeds != null && numberOfAvailableBeds > 0;
    }

    // Business logic method to allocate a bed
    public void allocateBed() {
        if (numberOfAvailableBeds <= 0) {
            throw new IllegalStateException("No beds available in room " + roomNumber);
        }
        numberOfAvailableBeds--;
    }

    // Business logic method to release a bed
    public void releaseBed() {
        if (numberOfAvailableBeds >= numberOfBeds) {
            throw new IllegalStateException("All beds are already available in room " + roomNumber);
        }
        numberOfAvailableBeds++;
    }
}
