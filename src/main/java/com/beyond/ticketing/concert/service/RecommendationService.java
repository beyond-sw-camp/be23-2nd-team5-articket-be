package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.ConcertSchedule;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.concert.dtos.ConcertListDto;
import com.beyond.ticketing.concert.dtos.InterestScheduleResDto;
import com.beyond.ticketing.concert.dtos.RecommendationKeywordResDto;
import com.beyond.ticketing.concert.dtos.RecommendationSectionResDto;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.ConcertScheduleRepository;
import com.beyond.ticketing.concert.repository.UserConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.performer.domain.PerformerMember;
import com.beyond.ticketing.performer.repository.MemberPerformerRepository;
import com.beyond.ticketing.performer.repository.PerformerConcertScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {
    private final MemberRepository memberRepository;
    private final UserConcertRepository userConcertRepository;
    private final MemberPerformerRepository memberPerformerRepository;
    private final ConcertRepository concertRepository;
    private final ConcertScheduleRepository concertScheduleRepository;
    private final PerformerConcertScheduleRepository performerConcertScheduleRepository;
    private final OrderRepository orderRepository;

    public RecommendationSectionResDto getRecommendationSections(String email) {
        List<RecommendationSectionResDto.SectionItem> sections = new ArrayList<>();

        if (email != null && !email.equals("anonymousUser")) {
            Member member = memberRepository.findByEmail(email).orElse(null);
            if (member != null) {
                // 1. 내 취향 장르 추천 - 내가 많이 예약한 장르의 최근 게시된 공연 목록
                sections.add(getUserGenreSection(member));

                // 2. 내 관심 아티스트 공연 추천 - 내가 관심 설정한 아티스트들의 게시된 공연 목록
                sections.add(getUserArtistSection(member));

                // 3. 인기 급상승 키워드 - 최근 예매수가 많이 집계된 공연 목록
                sections.add(getTrendingSection());
            } else {
                addGuestSections(sections);
            }
        } else {
            addGuestSections(sections);
        }

        return RecommendationSectionResDto.builder().sections(sections).build();
    }

    private RecommendationSectionResDto.SectionItem getUserGenreSection(Member member) {
        List<Object[]> categoryCounts = orderRepository.countOrdersByCategory(member);
        ConcertCategory favoriteCategory = categoryCounts.stream()
                .max((a, b) -> ((Long) a[1]).compareTo((Long) b[1]))
                .map(row -> (ConcertCategory) row[0])
                .orElse(null);

        List<ConcertListDto> concerts = new ArrayList<>();
        String title = "내 취향 장르 추천";

        if (favoriteCategory != null) {
            title = String.format("내 취향 [%s] 공연 추천", favoriteCategory.getDescription());
            concerts = concertRepository.findRanking(LocalDateTime.now().minusMonths(3), LocalDateTime.now(), favoriteCategory, PageRequest.of(0, 10))
                    .getContent().stream()
                    .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                    .collect(Collectors.toList());
        }

        if (concerts.isEmpty()) {
            // 취향 데이터 없으면 핫한 공연으로 대체
            return getHotConcertSection();
        }

        return RecommendationSectionResDto.SectionItem.builder()
                .title(title)
                .type(RecommendationSectionResDto.SectionType.USER_GENRE)
                .concerts(concerts)
                .build();
    }

    private RecommendationSectionResDto.SectionItem getUserArtistSection(Member member) {
        List<PerformerMember> likedPerformers = memberPerformerRepository.findByMember(member);
        List<Long> performerIds = likedPerformers.stream()
                .map(pm -> pm.getPerformer().getId())
                .collect(Collectors.toList());

        List<ConcertListDto> concerts = new ArrayList<>();
        if (!performerIds.isEmpty()) {
            // 관심 아티스트들의 공연 조회 (최신순 10개)
            // 여기서는 간단히 아티스트 ID 리스트로 공연 스케줄을 찾고 해당 공연들을 추출
            concerts = concertScheduleRepository.findByPerformerIds(performerIds, PageRequest.of(0, 20, Sort.by("playTime").descending()))
                    .getContent().stream()
                    .map(ConcertSchedule::getConcert)
                    .distinct()
                    .limit(10)
                    .map(ConcertListDto::fromEntity)
                    .collect(Collectors.toList());
        }

        if (concerts.isEmpty()) {
            // 관심 아티스트 없으면 실시간 랭킹으로 대체
            return getRealtimeRankingSection();
        }

        return RecommendationSectionResDto.SectionItem.builder()
                .title("내 관심 아티스트 공연 추천")
                .type(RecommendationSectionResDto.SectionType.USER_ARTIST)
                .concerts(concerts)
                .build();
    }

    private RecommendationSectionResDto.SectionItem getTrendingSection() {
        // 최근 7일간 예매수 기준
        List<ConcertListDto> concerts = concertRepository.findRanking(LocalDateTime.now().minusDays(7), LocalDateTime.now(), null, PageRequest.of(0, 10))
                .getContent().stream()
                .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                .collect(Collectors.toList());

        return RecommendationSectionResDto.SectionItem.builder()
                .title("인기 급상승 키워드")
                .type(RecommendationSectionResDto.SectionType.TRENDING)
                .concerts(concerts)
                .build();
    }

    private void addGuestSections(List<RecommendationSectionResDto.SectionItem> sections) {
        sections.add(getHotConcertSection());
        sections.add(getRandomGenreSection());
        sections.add(getRealtimeRankingSection());
    }

    private RecommendationSectionResDto.SectionItem getHotConcertSection() {
        // 좋아요가 많이 집계된 공연 (전체 기간 기준 상위 10개)
        // UserConcertRepository에 좋아요 집계 쿼리가 필요하나, 여기서는 간단히 랭킹 기능을 활용하거나 
        // 전체 기간 랭킹으로 대체 (기획상 좋아요 많이 집계된 = 핫한 공연)
        // 일단 좋아요 집계용 쿼리가 명시적이지 않으므로 전체 기간 랭킹 사용
        List<ConcertListDto> concerts = concertRepository.findRanking(LocalDateTime.now().minusYears(1), LocalDateTime.now(), null, PageRequest.of(0, 10))
                .getContent().stream()
                .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                .collect(Collectors.toList());

        return RecommendationSectionResDto.SectionItem.builder()
                .title("지금 가장 핫한 공연")
                .type(RecommendationSectionResDto.SectionType.HOT_CONCERT)
                .concerts(concerts)
                .build();
    }

    private RecommendationSectionResDto.SectionItem getRandomGenreSection() {
        ConcertCategory[] categories = ConcertCategory.values();
        ConcertCategory randomCategory = categories[new Random().nextInt(categories.length)];

        List<ConcertListDto> concerts = concertRepository.findRanking(LocalDateTime.now().minusMonths(6), LocalDateTime.now(), randomCategory, PageRequest.of(0, 10))
                .getContent().stream()
                .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                .collect(Collectors.toList());

        return RecommendationSectionResDto.SectionItem.builder()
                .title(String.format("오늘의 장르 추천 [%s]", randomCategory.getDescription()))
                .type(RecommendationSectionResDto.SectionType.RANDOM_GENRE)
                .concerts(concerts)
                .build();
    }

    private RecommendationSectionResDto.SectionItem getRealtimeRankingSection() {
        // 금일 기준 예매율이 가장 높은 공연 (최근 24시간)
        List<ConcertListDto> concerts = concertRepository.findRanking(LocalDateTime.now().minusDays(1), LocalDateTime.now(), null, PageRequest.of(0, 10))
                .getContent().stream()
                .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                .collect(Collectors.toList());

        return RecommendationSectionResDto.SectionItem.builder()
                .title("실시간 예매 랭킹")
                .type(RecommendationSectionResDto.SectionType.REALTIME_RANKING)
                .concerts(concerts)
                .build();
    }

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

        // 5. 기본 장르 키워드 추가 (키워드 개수 10개 채우기 위해)
        if (keywords.size() < 10) {
            for (com.beyond.ticketing.concert.domain.ConcertCategory category : com.beyond.ticketing.concert.domain.ConcertCategory.values()) {
                if (keywords.size() >= 10) break;
                boolean alreadyExists = keywords.stream().anyMatch(k -> 
                    k.getType() == RecommendationKeywordResDto.KeywordType.GENRE && k.getId().equals(category.name()));
                if (!alreadyExists) {
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.GENRE)
                        .id(category.name())
                        .label(category.getDescription())
                        .build());
                }
            }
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
