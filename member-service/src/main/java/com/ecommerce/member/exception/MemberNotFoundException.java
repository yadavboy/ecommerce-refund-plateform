package com.ecommerce.member.exception;

public class MemberNotFoundException extends RuntimeException {

    public MemberNotFoundException(Long memberId) {
        super("Member not found with ID: " + memberId);
    }
}
