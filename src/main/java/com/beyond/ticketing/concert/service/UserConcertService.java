package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.UserConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.OrderStatus;
import com.beyond.ticketing.payment.dtos.OrderDto;
import com.beyond.ticketing.payment.repository.OrderRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class UserConcertService {
    private final UserConcertRepository userConcertRepository;
    private final ConcertRepository concertRepository;
    private final MemberRepository memberRepository;
    private final OrderRepository orderRepository;

    @Autowired
    public UserConcertService(UserConcertRepository userConcertRepository, ConcertRepository concertRepository, MemberRepository memberRepository, OrderRepository orderRepository) {
        this.userConcertRepository = userConcertRepository;
        this.concertRepository = concertRepository;
        this.memberRepository = memberRepository;
        this.orderRepository = orderRepository;
    }

    public boolean toggleLike(String email, Long concertId) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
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
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));
        Concert concert = concertRepository.findById(concertId)
                .orElseThrow(() -> new EntityNotFoundException("공연을 찾을 수 없습니다."));

        // 리뷰 작성 권한 검증: 결제 완료(PAID) + 관람 일시 경과(playTime <= now)
        long paidOrderCount = orderRepository.countByMemberAndConcertIdAndStatusAndPlayTimeBefore(
                member, concertId, OrderStatus.PAID, LocalDateTime.now());

        if (paidOrderCount == 0) {
            throw new IllegalArgumentException("관람이 완료된 결제 내역이 있어야 리뷰를 작성할 수 있습니다.");
        }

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
    public Page<OrderDto> getReviewableOrders(String email, Pageable pageable) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));

        // 전체 주문에서 필터링하거나 전용 쿼리 사용 가능. 여기서는 간단히 전체 불러온 후 필터링 (데이터가 많지 않다고 가정)
        // 실제로는 Repository에 Specification이나 Query를 추가하는 것이 좋음.
        List<OrderDto> reviewableOrders = orderRepository.findByMember(member).stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID)
                .filter(o -> o.getOrderList().get(0).getSeat().getSchedule().getPlayTime().isBefore(LocalDateTime.now()))
                .map(o -> OrderDto.builder()
                        .concertId(o.getConcertId())
                        .concertName(o.getConcertName())
                        .concertUrl(o.getConcertUrl())
                        .scheduleDate(o.getScheduleDate())
                        .venueName(o.getVenueName())
                        .status(o.getStatus())
                        .amount(o.getAmount())
                        .build())
                .collect(Collectors.toList());

        // 간단한 페이징 처리
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), reviewableOrders.size());
        return new PageImpl<>(reviewableOrders.subList(start, end), pageable, reviewableOrders.size());
    }

    @Transactional(readOnly = true)
    public Page<LikedConcertResDto> getLikedConcerts(String email, Pageable pageable) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));

        return userConcertRepository.findByMemberAndIsLikedTrue(member, pageable)
                .map(LikedConcertResDto::fromEntity);
    }

    @Transactional(readOnly = true)
    public UserInteractionResDto getUserInteraction(String email, Long concertId) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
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
