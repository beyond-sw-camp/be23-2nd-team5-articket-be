package com.beyond.ticketing.performer.dtos;


import com.beyond.ticketing.performer.domain.Performer;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class PerformerCreateDto {
    @NotBlank
    private String name;
    private String profileImgUrl;
    private String description;
    private LocalDate birth;

    public Performer toEntity() {
        return Performer.builder()
                .name(this.name)
                .profileImgUrl(this.profileImgUrl)
                .description(this.description)
                .birth(this.birth)
                .build();
    }
}


