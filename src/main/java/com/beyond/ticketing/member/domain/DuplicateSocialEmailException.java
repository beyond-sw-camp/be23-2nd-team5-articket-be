package com.beyond.ticketing.member.domain;

public class DuplicateSocialEmailException extends RuntimeException {
    public DuplicateSocialEmailException(String message) {
        super(message);
    }
}
