package com.ecommerce.member.controller;

import com.ecommerce.member.dto.*;
import com.ecommerce.member.service.MemberService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    /** Registers a new member and returns the created member details. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse registerMember(
            @Valid @RequestBody MemberRequest request) {

        return memberService.registerMember(request);
    }

    /** Retrieves member details using the member ID. */
    @GetMapping("/{memberId}")
    public MemberResponse getMember(
            @PathVariable("memberId") Long memberId) {

        return memberService.getMember(memberId);
    }

    /** Checks whether the specified member is active and eligible. */
    @GetMapping("/{memberId}/validate")
    public boolean validateMember(
            @PathVariable("memberId") Long memberId) {

        return memberService.validateMember(memberId);
    }

    /** Updates the status of an existing member. */
    @PutMapping("/{memberId}/status")
    public MemberResponse updateMemberStatus(
            @PathVariable("memberId") Long memberId,
            @Valid @RequestBody MemberStatusUpdateRequest request) {

        return memberService.updateMemberStatus(memberId, request);
    }
}