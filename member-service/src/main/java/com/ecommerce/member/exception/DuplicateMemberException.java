package com.ecommerce.member.exception;

public class DuplicateMemberException extends RuntimeException {

    public DuplicateMemberException(String email) {
        super("Member already exists with email: " + email);
    }
}
