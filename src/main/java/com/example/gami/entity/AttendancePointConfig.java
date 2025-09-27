package com.example.gami.entity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.DynamicUpdate;

import java.io.Serializable;
import java.time.LocalDate;

@Entity
@Table(name = "attendance_point_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder(toBuilder = true)
@DynamicUpdate
public class AttendancePointConfig extends AbstractAuditingEntity<Long> implements Serializable {

    @Id
    private Integer dayOrder;

    @Column(nullable = false)
    private Integer points;
}
