package com.ecommerce.member.service.impl;

import com.ecommerce.member.dto.*;
import com.ecommerce.member.entity.Member;
import com.ecommerce.member.enums.MemberStatus;
import com.ecommerce.member.exception.DuplicateMemberException;
import com.ecommerce.member.exception.MemberNotFoundException;
import com.ecommerce.member.repository.MemberRepository;
import com.ecommerce.member.service.MemberService;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;

    @Override
    public MemberResponse registerMember(MemberRequest request) {

        if (memberRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateMemberException(request.getEmail());
        }

        Member member = Member.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .mobileNumber(request.getMobileNumber())
                .status(MemberStatus.ACTIVE)
                .build();

        try {
            Member savedMember = memberRepository.saveAndFlush(member);
            return mapToResponse(savedMember);
        } catch (DataIntegrityViolationException ex) {
            // Database unique constraint protects against concurrent duplicates.
            throw new DuplicateMemberException(request.getEmail());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse getMember(Long memberId) {

        Member member = getMemberEntity(memberId);

        return mapToResponse(member);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean validateMember(Long memberId) {

        Member member = getMemberEntity(memberId);

        return member.getStatus() == MemberStatus.ACTIVE;
    }

    @Override
    public MemberResponse updateMemberStatus(
            Long memberId,
            MemberStatusUpdateRequest request) {

        Member member = getMemberEntity(memberId);

        member.setStatus(request.getStatus());

        return mapToResponse(memberRepository.save(member));
    }

    /**
     * Retrieves a member by ID or throws an exception when not found.
     */
    private Member getMemberEntity(Long memberId) {

        return memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new MemberNotFoundException(memberId));
    }

    /**
     * Converts Member entity into MemberResponse DTO.
     */
    private MemberResponse mapToResponse(Member member) {

        return MemberResponse.builder()
                .memberId(member.getMemberId())
                .firstName(member.getFirstName())
                .lastName(member.getLastName())
                .email(member.getEmail())
                .mobileNumber(member.getMobileNumber())
                .status(member.getStatus())
                .memberCreatedAt(member.getMemberCreatedAt())
                .memberUpdatedAt(member.getMemberUpdatedAt())
                .build();
    }
}