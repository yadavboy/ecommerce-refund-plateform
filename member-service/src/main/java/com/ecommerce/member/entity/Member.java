package com.ecommerce.member.entity;

import com.ecommerce.member.enums.MemberStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "members")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long memberId;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String mobileNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberStatus status;

    @Column(
            name = "member_created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP(6)"
    )
    private Instant memberCreatedAt;

    @Column(
            name = "member_updated_at",
            columnDefinition = "TIMESTAMP(6)"
    )
    private Instant memberUpdatedAt;

    /**
     * Initializes member timestamps before inserting a new member.
     */
    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();

        this.memberCreatedAt = now;
        this.memberUpdatedAt = now;

        if (this.status == null) {
            this.status = MemberStatus.ACTIVE;
        }
    }

    /**
     * Updates the last modified timestamp before updating a member.
     */
    @PreUpdate
    public void preUpdate() {
        this.memberUpdatedAt = Instant.now();
    }
}