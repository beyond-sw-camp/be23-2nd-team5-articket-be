package com.beyond.ticketing.concert.domain;

import lombok.Getter;

@Getter
public enum ConcertCategory {
    MUSICAL("뮤지컬"),
    CONCERT("콘서트"),
    THEATRE("연극"),
    CLASSIC("클래식/오페라"),
    SPORTS("스포츠"),
    EXHIBITION("전시/행사"),
    FAMILY("가족/아동"),
    OTHER("기타");

    private final String description;

    ConcertCategory(String description) {
        this.description = description;
    }
}
