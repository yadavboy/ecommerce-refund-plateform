package com.ecommerce.member.service;

import com.ecommerce.member.dto.MemberRequest;
import com.ecommerce.member.dto.MemberResponse;
import com.ecommerce.member.dto.MemberStatusUpdateRequest;

public interface MemberService {

    MemberResponse registerMember(MemberRequest request);

    MemberResponse getMember(Long memberId);

    boolean validateMember(Long memberId);

    MemberResponse updateMemberStatus(
            Long memberId,
            MemberStatusUpdateRequest request
    );
}
