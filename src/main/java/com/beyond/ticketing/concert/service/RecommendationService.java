package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.Concert;
import com.beyond.ticketing.concert.domain.ConcertCategory;
import com.beyond.ticketing.concert.domain.ConcertPerformer;
import com.beyond.ticketing.concert.domain.ConcertStatus;
import com.beyond.ticketing.concert.domain.UserConcert;
import com.beyond.ticketing.concert.dtos.ConcertListDto;
import com.beyond.ticketing.concert.dtos.InterestConcertResDto;
import com.beyond.ticketing.concert.dtos.RecommendationKeywordResDto;
import com.beyond.ticketing.concert.dtos.RecommendationSectionResDto;
import com.beyond.ticketing.concert.repository.ConcertPerformerRepository;
import com.beyond.ticketing.concert.repository.ConcertRepository;
import com.beyond.ticketing.concert.repository.UserConcertRepository;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.performer.repository.MemberPerformerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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
    private final ConcertPerformerRepository concertPerformerRepository;
    private final OrderRepository orderRepository;

    // ── 추천 섹션 ─────────────────────────────────────────────────────────────

    public RecommendationSectionResDto getRecommendationSections(String email) {
        List<RecommendationSectionResDto.SectionItem> sections = new ArrayList<>();

        if (email != null && !email.equals("anonymousUser")) {
            Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO).orElse(null);
            if (member != null) {
                sections.add(getUserGenreSection(member));
                sections.add(getUserArtistSection(member));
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
            concerts = concertRepository.findRanking(
                            LocalDateTime.now().minusMonths(3), LocalDateTime.now(),
                            favoriteCategory, PageRequest.of(0, 10))
                    .getContent().stream()
                    .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                    .collect(Collectors.toList());
        }

        if (concerts.isEmpty()) {
            return getHotConcertSection();
        }

        return RecommendationSectionResDto.SectionItem.builder()
                .title(title)
                .type(RecommendationSectionResDto.SectionType.USER_GENRE)
                .concerts(concerts)
                .build();
    }

    /**
     * 관심 아티스트 공연 추천 - 공연 레벨 캐스팅(ConcertPerformer) 기준으로 조회.
     * 기존 회차(PerformerConcertSchedule) 기반에서 변경:
     *   - 회차 수만큼 같은 공연이 중복 노출되던 문제 해소
     *   - "아이유가 나오는 공연"을 하나의 카드로 통합 표시
     */
    private RecommendationSectionResDto.SectionItem getUserArtistSection(Member member) {
        List<Long> performerIds = memberPerformerRepository.findByMember(member).stream()
                .map(pm -> pm.getPerformer().getId())
                .collect(Collectors.toList());

        List<ConcertListDto> concerts = new ArrayList<>();
        if (!performerIds.isEmpty()) {
            concerts = concertRepository.findByPerformerIdsViaMainCast(
                            performerIds,
                            List.of(ConcertStatus.UPCOMING, ConcertStatus.AVAILABLE),
                            PageRequest.of(0, 10))
                    .getContent().stream()
                    .map(ConcertListDto::fromEntity)
                    .collect(Collectors.toList());
        }

        if (concerts.isEmpty()) {
            return getRealtimeRankingSection();
        }

        return RecommendationSectionResDto.SectionItem.builder()
                .title("내 관심 아티스트 공연 추천")
                .type(RecommendationSectionResDto.SectionType.USER_ARTIST)
                .concerts(concerts)
                .build();
    }

    private RecommendationSectionResDto.SectionItem getTrendingSection() {
        List<ConcertListDto> concerts = concertRepository
                .findRanking(LocalDateTime.now().minusDays(7), LocalDateTime.now(), null, PageRequest.of(0, 10))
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
        List<ConcertListDto> concerts = concertRepository
                .findRanking(LocalDateTime.now().minusYears(1), LocalDateTime.now(), null, PageRequest.of(0, 10))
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

        List<ConcertListDto> concerts = concertRepository
                .findRanking(LocalDateTime.now().minusMonths(6), LocalDateTime.now(), randomCategory, PageRequest.of(0, 10))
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
        List<ConcertListDto> concerts = concertRepository
                .findRanking(LocalDateTime.now().minusDays(1), LocalDateTime.now(), null, PageRequest.of(0, 10))
                .getContent().stream()
                .map(row -> ConcertListDto.fromEntity((Concert) row[0]))
                .collect(Collectors.toList());

        return RecommendationSectionResDto.SectionItem.builder()
                .title("실시간 예매 랭킹")
                .type(RecommendationSectionResDto.SectionType.REALTIME_RANKING)
                .concerts(concerts)
                .build();
    }

    // ── 추천 키워드 ───────────────────────────────────────────────────────────

    public RecommendationKeywordResDto getRecommendationKeywords(String email) {
        List<RecommendationKeywordResDto.KeywordItem> keywords = new ArrayList<>();

        if (email != null && !email.equals("anonymousUser")) {
            Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO).orElse(null);
            if (member != null) {
                // 팔로우한 아티스트 기반 키워드 (최대 3개)
                memberPerformerRepository.findByMember(member).stream().limit(3).forEach(pm ->
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.PERFORMER)
                        .id(pm.getPerformer().getId().toString())
                        .label(pm.getPerformer().getName())
                        .build())
                );

                // 좋아요한 공연 기반 키워드 (최대 3개)
                List<UserConcert> likedConcerts = userConcertRepository.findByMemberAndIsLikedTrue(member);
                likedConcerts.stream().limit(3).forEach(uc ->
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.CONCERT)
                        .id(uc.getConcert().getId().toString())
                        .label(uc.getConcert().getTitle())
                        .build())
                );

                // 선호 장르 (좋아요한 공연의 장르 중 빈도 높은 것)
                if (!likedConcerts.isEmpty() && likedConcerts.get(0).getConcert().getCategory() != null) {
                    keywords.add(RecommendationKeywordResDto.KeywordItem.builder()
                        .type(RecommendationKeywordResDto.KeywordType.GENRE)
                        .id(likedConcerts.get(0).getConcert().getCategory().name())
                        .label(likedConcerts.get(0).getConcert().getCategory().name())
                        .build());
                }
            }
        }

        // 트렌딩 기본 키워드 보충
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

        // 장르 키워드로 10개 채우기
        if (keywords.size() < 10) {
            for (ConcertCategory category : ConcertCategory.values()) {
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

    // ── 나의 공연 비서 ────────────────────────────────────────────────────────

    /**
     * 나의 공연 비서 - 공연 중심(Concert-centric) 목록 조회.
     *
     * <p>변경 전: 회차(Schedule) 단위 카드 → 같은 공연이 회차 수만큼 중복 노출.
     * <p>변경 후: 공연(Concert) 단위 카드 하나 + 팔로우 아티스트 태그(matchedPerformers).
     *            공연 레벨 캐스팅(ConcertPerformer)을 기준으로 매칭하므로
     *            더블 캐스팅 여부와 무관하게 정확하게 "이 공연에 내 아티스트가 출연"을 표시.
     */
    public Page<InterestConcertResDto> getInterestConcerts(String email, Pageable pageable) {
        if (email == null || email.equals("anonymousUser")) {
            return Page.empty(pageable);
        }

        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new IllegalArgumentException("회원을 찾을 수 없습니다."));

        // 1. 좋아요한 공연 ID
        List<Long> likedConcertIds = userConcertRepository.findByMemberAndIsLikedTrue(member).stream()
                .map(uc -> uc.getConcert().getId())
                .collect(Collectors.toList());

        // 2. 팔로우한 아티스트 ID
        List<Long> followedPerformerIds = memberPerformerRepository.findByMember(member).stream()
                .map(pm -> pm.getPerformer().getId())
                .collect(Collectors.toList());

        if (likedConcertIds.isEmpty() && followedPerformerIds.isEmpty()) {
            return Page.empty(pageable);
        }

        // 3. 공연 단위 조회 (좋아요 공연 + 팔로우 아티스트 출연 공연, 중복 제거)
        Page<Concert> concerts = concertRepository.findByLikedConcertIdsOrPerformerIds(
                likedConcertIds, followedPerformerIds, pageable);

        List<Long> concertIds = concerts.getContent().stream()
                .map(Concert::getId)
                .collect(Collectors.toList());

        // 4. 팔로우 아티스트 중 각 공연에 출연하는 아티스트를 공연 레벨 캐스팅으로 batch 조회
        Map<Long, List<ConcertPerformer>> concertPerformerMap =
                (concertIds.isEmpty() || followedPerformerIds.isEmpty())
                        ? Collections.emptyMap()
                        : concertPerformerRepository.findByConcertIdsAndPerformerIds(concertIds, followedPerformerIds)
                                .stream()
                                .collect(Collectors.groupingBy(cp -> cp.getConcert().getId()));

        // 5. Concert → InterestConcertResDto 매핑
        return concerts.map(concert -> {
            List<InterestConcertResDto.MatchedPerformer> matchedPerformers =
                    concertPerformerMap.getOrDefault(concert.getId(), Collections.emptyList()).stream()
                            .map(cp -> InterestConcertResDto.MatchedPerformer.builder()
                                    .id(cp.getPerformer().getId())
                                    .name(cp.getPerformer().getName())
                                    .profileImgUrl(cp.getPerformer().getProfileImgUrl())
                                    .roleName(cp.getRoleName())
                                    .build())
                            .collect(Collectors.toList());

            return InterestConcertResDto.builder()
                    .concertId(concert.getId())
                    .concertTitle(concert.getTitle())
                    .posterUrl(concert.getThumImgUrl())
                    .category(concert.getCategory() != null ? concert.getCategory().getDescription() : null)
                    .scheduleStartDate(concert.getScheduleStartDate())
                    .scheduleEndDate(concert.getScheduleEndDate())
                    .status(concert.getStatus().name())
                    .liked(likedConcertIds.contains(concert.getId()))
                    .matchedPerformers(matchedPerformers)
                    .build();
        });
    }
}