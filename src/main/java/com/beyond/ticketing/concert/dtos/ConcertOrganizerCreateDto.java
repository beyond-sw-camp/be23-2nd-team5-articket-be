package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.seat.domain.SeatMap;
import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertOrganizerCreateDto {
    @NotBlank
    private String title;

    @NotNull
    private ConcertCategory category;

    private ConcertStatus status;

    @NotNull
    @Min(0)
    private Integer ageLimit;

    @NotNull
    private Long seatMapId;

    private MultipartFile thumImg;
    
    private List<MultipartFile> detailImgs;
    
    @Setter
    private String thumImgUrl;

    @Setter
    private List<String> detailImgUrls;

    public Concert toEntity(Member member, SeatMap seatMap){
        return Concert.builder()
                .title(title)
                .category(category)
                .status(status != null ? status : ConcertStatus.DRAFT)
                .member(member)
                .seatMap(seatMap)
                .ageLimit(ageLimit)
                .thumImgUrl(thumImgUrl)
                .detailImgUrls(detailImgUrls)
                .build();
    }
}
