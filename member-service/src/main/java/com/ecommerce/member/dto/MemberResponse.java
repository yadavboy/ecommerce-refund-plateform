
package com.ecommerce.member.dto;

import com.ecommerce.member.enums.MemberStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class MemberResponse {

    private Long memberId;
    private String firstName;
    private String lastName;
    private String email;
    private String mobileNumber;
    private MemberStatus status;

    private Instant memberCreatedAt;
    private Instant memberUpdatedAt;
}