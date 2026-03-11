package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.concert.dtos.InterestScheduleResDto;
import com.beyond.ticketing.concert.dtos.RecommendationKeywordResDto;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.concert.repository.UserConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.performer.domain.PerformerMember;
import com.beyond.ticketing.performer.repository.MemberPerformerRepository;
import com.beyond.ticketing.performer.repository.PerformerConcertScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {
    private final MemberRepository memberRepository;
    private final UserConcertRepository userConcertRepository;
    private final MemberPerformerRepository memberPerformerRepository;
    private final ConcertScheduleRepository concertScheduleRepository;
    private final PerformerConcertScheduleRepository performerConcertScheduleRepository;

    public RecommendationKeywordResDto getRecommendationKeywords(String email) {
        List<RecommendationKeywordResDto.KeywordItem> keywords = new ArrayList<>();

        if (email != null && !email.equals("anonymousUser")) {
            Member member = memberRepository.findByEmail(email).orElse(null);
            if (member != null) {
                // 1. 좋아요한 공연자 기반 키워드 (최대 3개)
                List<PerformerMember> likedPerformers = memberPerformerRepository.findByMember(member);
                likedPerformers.stream().limit(3).forEach(pm -> 
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.PERFORMER)
                        .id(pm.getPerformer().getId().toString())
                        .label(pm.getPerformer().getName())
                        .build())
                );

                // 2. 좋아요한 공연 기반 키워드 (최대 3개)
                List<UserConcert> likedConcerts = userConcertRepository.findByMemberAndIsLikedTrue(member);
                likedConcerts.stream().limit(3).forEach(uc -> 
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.CONCERT)
                        .id(uc.getConcert().getId().toString())
                        .label(uc.getConcert().getTitle())
                        .build())
                );

                // 3. 선호 장르 (간단히 좋아요한 공연의 장르 중 빈도 높은 것 추출 가능하나 여기서는 첫번째 장르 사용)
                if (!likedConcerts.isEmpty() && likedConcerts.get(0).getConcert().getCategory() != null) {
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.GENRE)
                        .id(likedConcerts.get(0).getConcert().getCategory().name())
                        .label(likedConcerts.get(0).getConcert().getCategory().name())
                        .build());
                }
            }
        }

        // 4. 트렌딩/기본 키워드 추가 (모자란 만큼 또는 항상 추가)
        if (keywords.size() < 10) {
            keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                .type(RecommendationKeywordResDto.KeywordType.TRENDING)
                .id("TREND_1")
                .label("인기 급상승 공연")
                .build());
            keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                .type(RecommendationKeywordResDto.KeywordType.TRENDING)
                .id("TREND_2")
                .label("이번 주말 추천")
                .build());
        }

        return RecommendationKeywordResDto.builder()
            .keywords(keywords.stream().limit(10).collect(Collectors.toList()))
            .build();
    }

    public Page<InterestScheduleResDto> getInterestSchedules(String email, Pageable pageable) {
        if (email == null || email.equals("anonymousUser")) {
            return Page.empty(pageable);
        }

        Member member = memberRepository.findByEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 1. 관심 목록 ID 추출
        List<Long> concertIds = userConcertRepository.findByMemberAndIsLikedTrue(member).stream()
            .map(uc -> uc.getConcert().getId())
            .collect(Collectors.toList());

        List<Long> performerIds = memberPerformerRepository.findByMember(member).stream()
            .map(pm -> pm.getPerformer().getId())
            .collect(Collectors.toList());

        if (concertIds.isEmpty() && performerIds.isEmpty()) {
            return Page.empty(pageable);
        }

        // 2. 통합 쿼리 실행
        Page<ConcertSchedule> schedules = concertScheduleRepository.findByConcertIdsOrPerformerIds(concertIds, performerIds, pageable);

        // 3. 응답 매핑 및 '추천 사유(MatchedInterest)' 구성
        return schedules.map(cs -> {
            List<InterestScheduleResDto.MatchedInterest> matchedInterests = new ArrayList<>();
            
            // 공연 좋아요 여부 확인
            if (concertIds.contains(cs.getConcert().getId())) {
                matchedInterests.add(InterestScheduleResDto.MatchedInterest.builder()
                    .type("CONCERT")
                    .name(cs.getConcert().getTitle())
                    .build());
            }

            // 출연진 좋아요 여부 확인 (이 스케줄에 출연하는 출연진 중 내가 좋아하는 사람)
            performerConcertScheduleRepository.findByConcertScheduleId(cs.getId()).stream()
                .filter(pcs -> performerIds.contains(pcs.getPerformer().getId()))
                .forEach(pcs -> matchedInterests.add(InterestScheduleResDto.MatchedInterest.builder()
                    .type("PERFORMER")
                    .name(pcs.getPerformer().getName())
                    .imgUrl(pcs.getPerformer().getProfileImgUrl())
                    .build()));

            return InterestScheduleResDto.builder()
                .scheduleId(cs.getId())
                .concertTitle(cs.getConcert().getTitle())
                .startAt(cs.getPlayTime())
                .status(cs.getStatus().name())
                .matchedInterests(matchedInterests)
                .build();
        });
    }
}
