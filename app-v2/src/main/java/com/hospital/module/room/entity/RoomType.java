package com.hospital.module.room.entity;

import com.hospital.common.entity.BaseAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * RoomType Entity - Represents types of hospital rooms
 * (e.g., General Ward, ICU, Private Room, Semi-Private)
 */
@Entity
@Table(
    name = "room_type",
    indexes = {
        @Index(name = "idx_room_type_name", columnList = "type_of_room", unique = true)
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
@EqualsAndHashCode(of = "id", callSuper = false)
public class RoomType extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Room type is required")
    @Size(max = 100, message = "Room type cannot exceed 100 characters")
    @Column(name = "type_of_room", nullable = false, unique = true, length = 100)
    private String typeOfRoom;

    @NotNull(message = "Room cost is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Room cost must be greater than 0")
    @Column(name = "room_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal roomCost;
}
