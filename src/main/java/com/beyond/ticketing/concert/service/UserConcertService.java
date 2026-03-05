package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.UserConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class UserConcertService {
    private final UserConcertRepository userConcertRepository;
    private final ConcertRepository concertRepository;
    private final MemberRepository memberRepository;

    @Autowired
    public UserConcertService(UserConcertRepository userConcertRepository, ConcertRepository concertRepository, MemberRepository memberRepository) {
        this.userConcertRepository = userConcertRepository;
        this.concertRepository = concertRepository;
        this.memberRepository = memberRepository;
    }

    public boolean toggleLike(String email, Long concertId) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

        UserConcert userConcert = userConcertRepository.findByConcertAndMember(concert, member)
                .orElseGet(() -> UserConcert.builder()
                        .concert(concert)
                        .member(member)
                        .isLiked(false)
                        .build());

        userConcert.toggleLike();
        userConcertRepository.save(userConcert);
        return userConcert.getIsLiked();
    }

    public Map<String, Object> updateReview(String email, Long concertId, ReviewCreateDto dto) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

        UserConcert userConcert = userConcertRepository.findByConcertAndMember(concert, member)
                .orElseGet(() -> UserConcert.builder()
                        .concert(concert)
                        .member(member)
                        .build());

        userConcert.updateReview(dto.getRating(), dto.getReviewContent());
        userConcertRepository.save(userConcert);

        return Map.of("concertId", concertId, "rating", userConcert.getRating());
    }

    @Transactional(readOnly = true)
    public UserInteractionResDto getUserInteraction(String email, Long concertId) {
        Member member = memberRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

        Optional<UserConcert> userConcert = userConcertRepository.findByConcertAndMember(concert, member);

        return userConcert.map(uc -> UserInteractionResDto.builder()
                .rating(uc.getRating())
                .reviewContent(uc.getReviewContent())
                .isLiked(uc.getIsLiked())
                .build())
                .orElse(UserInteractionResDto.builder()
                        .isLiked(false)
                        .build());
    }

    @Transactional(readOnly = true)
    public ConcertStatsResDto getConcertStats(Long concertId) {
        concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

        List<Object[]> statsList = userConcertRepository.findStatsByConcertId(concertId);
        Object[] stats = statsList.isEmpty() ? new Object[]{null, 0L, 0L} : statsList.get(0);

        Double avgRating = stats[0] != null ? ((Number) stats[0]).doubleValue() : 0.0;
        Long reviewCount = stats[1] != null ? ((Number) stats[1]).longValue() : 0L;
        Long likeCount = stats[2] != null ? ((Number) stats[2]).longValue() : 0L;

        return ConcertStatsResDto.builder()
                .avgRating(Math.round(avgRating * 10) / 10.0)
                .reviewCount(reviewCount)
                .likeCount(likeCount)
                .build();
    }

    @Transactional(readOnly = true)
    public Page<ReviewResDto> getReviews(Long concertId, Pageable pageable) {
        return userConcertRepository.findReviewsByConcertId(concertId, pageable)
                .map(uc -> ReviewResDto.builder()
                        .memberNickname(uc.getMember().getName()) // 닉네임 필드가 따로 없으면 name 사용
                        .rating(uc.getRating())
                        .reviewContent(uc.getReviewContent())
                        .createdAt(uc.getCreated_time()) // BaseTimeEntity 필드명 확인됨
                        .build());
    }

    @Transactional(readOnly = true)
    public Page<BestReviewResDto> getBestReviews(Pageable pageable) {
        return userConcertRepository.findBestReviews(pageable)
                .map(uc -> BestReviewResDto.builder()
                        .id(uc.getId())
                        .concertId(uc.getConcert().getId())
                        .concertTitle(uc.getConcert().getTitle())
                        .concertThumbnailUrl(uc.getConcert().getThumImgUrl())
                        .nickname(uc.getMember().getName())
                        .rating(uc.getRating())
                        .content(uc.getReviewContent())
                        .build());
    }
}
