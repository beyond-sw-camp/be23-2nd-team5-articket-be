package com.beyond.ticketing.performer.dtos;


import com.beyond.ticketing.performer.domain.Performer;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class PerformerCreateDto {
    @NotBlank
    private String name;
    private MultipartFile profileImg;
    private String description;
    private LocalDate birth;

    public Performer toEntity(String profileImgUrl) {
        return Performer.builder()
                .name(this.name)
                .profileImgUrl(profileImgUrl)
                .description(this.description)
                .birth(this.birth)
                .build();
    }
}


