package com.beyond.ticketing.concert.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Builder
public class Promotion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(length = 2000)
    private String mainBannerUrl;

    @Column(length = 2000)
    private String detailImageUrl;

    private Integer displayOrder;

    public void updatePromotion(String title, String mainBannerUrl, String detailImageUrl, Integer displayOrder) {
        if (title != null) this.title = title;
        if (mainBannerUrl != null) this.mainBannerUrl = mainBannerUrl;
        if (detailImageUrl != null) this.detailImageUrl = detailImageUrl;
        if (displayOrder != null) this.displayOrder = displayOrder;
    }
}
