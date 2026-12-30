package com.ecommerce.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "member-service",
        url = "${services.member.url}"
)
public interface MemberServiceClient {

    /** Checks whether a member is active. */
    @GetMapping("/api/members/{memberId}/validate")
    Boolean validateMember(@PathVariable("memberId") Long memberId);
}