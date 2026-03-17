package com.beyond.ticketing.concert.dtos;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.seat.domain.SeatMap;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ConcertOrganizerUpdateDto {
    @NotBlank(message = "공연 제목은 필수입니다.")
    private String title;

    @NotNull(message = "공연 카테고리는 필수입니다.")
    private ConcertCategory category;

    // 공연 상태는 회차 상태에서 자동 동기화하므로 수정 화면에서 받지 않음
    private ConcertStatus status;

    @NotNull(message = "연령 제한은 필수입니다.")
    @Min(value = 0, message = "연령 제한은 0 이상이어야 합니다.")
    private Integer ageLimit;

    @NotNull(message = "좌석맵 ID는 필수입니다.")
    private Long seatMapId;

    private MultipartFile newThumImg;

    private List<MultipartFile> newDetailImgs;

    @Setter
    private String thumImgUrl;

    @Setter
    private List<String> detailImgUrls;

    public Concert toEntity(Concert existingConcert, SeatMap seatMap) {
        return Concert.builder()
                .id(existingConcert.getId())
                .title(title)
                .category(category)
                // 상태값을 보내지 않으면 기존 공연 상태를 그대로 유지한다.
                .status(status != null ? status : existingConcert.getStatus())
                .member(existingConcert.getMember())
                .seatMap(seatMap)
                .ageLimit(ageLimit)
                .thumImgUrl(thumImgUrl != null ? thumImgUrl : existingConcert.getThumImgUrl())
                .detailImgUrls(detailImgUrls != null ? detailImgUrls : existingConcert.getDetailImgUrls())
                .build();
    }
}
