
package com.ecommerce.member.dto;

import com.ecommerce.member.enums.MemberStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MemberStatusUpdateRequest {

    @NotNull(message = "Member status is required")
    private MemberStatus status;
}
