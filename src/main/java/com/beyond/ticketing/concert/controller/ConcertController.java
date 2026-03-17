package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.*;
import com.beyond.ticketing.concert.service.ConcertService;
import com.beyond.ticketing.payment.dtos.OrderDto;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.beyond.ticketing.concert.dtos.OrganizerSettlementReportDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/concerts")
public class ConcertController {
    private final ConcertService concertService;

    @Autowired
    public ConcertController(ConcertService concertService) {
        this.concertService = concertService;
    }

    /* ******************* COMMON ******************* */
    // 공연 랭킹 조회
    @GetMapping("/ranking")
    public ResponseEntity<ConcertRankingResDto> getRanking(
            @RequestParam(required = true) String period,
            @RequestParam(required = false) String baseDate,
            @RequestParam(required = false) String category,
            @PageableDefault(size = 30) Pageable pageable
    ) {
        ConcertRankingResDto result = concertService.getRanking(period, baseDate, category, pageable);
        return ResponseEntity.ok(result);
    }

    // 공연목록
    @GetMapping("")
    public ResponseEntity<?> findAll(Pageable pageable, ConcertListDto dto){
        Page<ConcertListDto> concertResDtoList = concertService.findAll(pageable, dto);
        return ResponseEntity.status(HttpStatus.OK).body(concertResDtoList);
    }

    // 오픈 예정 공연 목록
    @GetMapping("/upcoming")
    public ResponseEntity<Page<ConcertUpcomingResDto>> getUpcomingConcerts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) List<String> regions,
            @PageableDefault(size = 20, sort = "ticketingOpenAt", direction = Sort.Direction.ASC) Pageable pageable) {
        Page<ConcertUpcomingResDto> result = concertService.getUpcomingConcerts(category, regions, pageable);
        return ResponseEntity.ok(result);
    }

    // 공연 상세조회
    @GetMapping("/{concertId}")
    public ResponseEntity<ConcertDetailDto> getDetail(
            Authentication authentication,
            @PathVariable Long concertId
    ) {
        // AnonymousAuthenticationToken(비로그인)이면 null로 처리
        String principal = (authentication == null || authentication instanceof AnonymousAuthenticationToken)
                ? null
                : (String) authentication.getPrincipal();
        ConcertDetailDto dto = concertService.getDetail(principal, concertId);
        return ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    // concertId에 따른 회차 조회
    @GetMapping("/{concertId}/schedules")
    public ResponseEntity<Page<ConcertScheduleResponseDto>> getSchedules(
            @PathVariable Long concertId,
            @PageableDefault(size = 10, sort = "playTime", direction = Sort.Direction.ASC) Pageable pageable) {

        Page<ConcertScheduleResponseDto> schedules = concertService.getSchedulesByConcertId(concertId, pageable);
        return ResponseEntity.ok(schedules);
    }

    // concertId에 따른 정책 조회
    @GetMapping("/{concertId}/policies")
    public ResponseEntity<List<ConcertPolicyResDto>> getPolicies(@PathVariable Long concertId) {
        List<ConcertPolicyResDto> policies = concertService.getPoliciesByConcertId(concertId);
        return ResponseEntity.ok(policies);
    }

    /* ******************* ORGANIZER ******************* */
    // 공연 등록
    @PostMapping(value = "/organizer/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> create(
            @AuthenticationPrincipal String principal,
            @RequestPart("dto") @Valid ConcertOrganizerCreateDto dto,
            @RequestPart(value = "thumImg", required = false) MultipartFile thumImg,
            @RequestPart(value = "detailImgs", required = false) List<MultipartFile> detailImgs
    ) {
        dto.setThumImg(thumImg);
        dto.setDetailImgs(detailImgs);
        concertService.save(principal, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(null);
    }

    // 공연 수정
    @PutMapping(value = "/organizer/{concertId}/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> update(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId,
            @RequestPart("dto") @Valid ConcertOrganizerUpdateDto dto,
            @RequestPart(value = "newThumImg", required = false) MultipartFile newThumImg,
            @RequestPart(value = "newDetailImgs", required = false) List<MultipartFile> newDetailImgs
    ) {
        dto.setNewThumImg(newThumImg);
        dto.setNewDetailImgs(newDetailImgs);
        concertService.update(principal, concertId, dto);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    // 내 공연 목록 조회
    @GetMapping("/organizer")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Page<ConcertOrganizerListDto>> getMyConcerts(
            @AuthenticationPrincipal String principal,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        Page<ConcertOrganizerListDto> concerts = concertService.getMyConcerts(principal, keyword, pageable);

        return ResponseEntity.ok(concerts);
    }

    // 공연 숨기기
    @PostMapping("/organizer/{concertId}/hide")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> hide(@AuthenticationPrincipal String principal, @PathVariable Long concertId) {
        concertService.hideConcert(principal, concertId);
        return ResponseEntity.ok().build();
    }

    // 공연 숨김 해제 (보이기)
    @PostMapping("/organizer/{concertId}/show")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> show(@AuthenticationPrincipal String principal, @PathVariable Long concertId) {
        concertService.showConcert(principal, concertId);
        return ResponseEntity.ok().build();
    }

    // 공연 판매 요약
    @GetMapping("/organizer/{concertId}/stats")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertStatsDto> getStats(
            @AuthenticationPrincipal String principal,
            @PathVariable Long concertId
    ) {
        ConcertStatsDto stats = concertService.getStats(principal, concertId);
        return ResponseEntity.ok(stats);
    }

    // 주최자 대시보드 데이터(카드/테이블/그래프)
    @GetMapping("/organizer/dashboard/overview")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizerDashboardOverviewDto> getDashboardOverview(
            @AuthenticationPrincipal String principal
    ) {
        return ResponseEntity.ok(concertService.getDashboardOverview(principal));
    }

    // concertId에 따른 회차 생성
    @PostMapping("/organizer/{concertId}/schedules")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertScheduleResponseDto> createSchedule(
            @PathVariable Long concertId,
            @RequestBody ConcertScheduleRequestDto requestDto) {

        ConcertScheduleResponseDto response = concertService.createSchedule(concertId, requestDto);
        return ResponseEntity.ok(response);
    }

    // 여러 날짜 회차 일괄 생성
    @PostMapping("/organizer/{concertId}/schedules/bulk")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<ConcertScheduleResponseDto>> createBulkSchedules(
            @PathVariable Long concertId,
            @RequestBody BulkScheduleCreateDto dto) {
        return ResponseEntity.ok(concertService.createBulkSchedules(concertId, dto));
    }

    // 회차 수정
    @PutMapping("/organizer/schedules/{scheduleId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertScheduleResponseDto> updateSchedule(
            @PathVariable Long scheduleId,
            @RequestBody ConcertScheduleUpdateRequestDto requestDto) {

        return ResponseEntity.ok(concertService.updateSchedule(scheduleId, requestDto));
    }

    // 회차 삭제
    @DeleteMapping("/organizer/schedules/{scheduleId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> deleteSchedule(@PathVariable Long scheduleId) {
        concertService.deleteSchedule(scheduleId);
        return ResponseEntity.ok().build();
    }

    // concertId에 따른 공연 정책 생성
    @PostMapping("/organizer/{concertId}/policies")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertPolicyResDto> createPolicy(
            @PathVariable Long concertId,
            @Valid @RequestBody ConcertPolicyCreateDto dto) {
        ConcertPolicyResDto result = concertService.createPolicy(concertId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    // 공연 정책 수정
    @PutMapping("/organizer/policies/{policyId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ConcertPolicyResDto> updatePolicy(
            @PathVariable Long policyId,
            @Valid @RequestBody ConcertPolicyCreateDto dto) {
        ConcertPolicyResDto result = concertService.updatePolicy(policyId, dto);
        return ResponseEntity.ok(result);
    }

    // 공연 정책 삭제
    @DeleteMapping("/organizer/policies/{policyId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> deletePolicy(@PathVariable Long policyId) {
        concertService.deletePolicy(policyId);
        return ResponseEntity.noContent().build();
    }

    // 공연별 주문 목록 조회
    @GetMapping("/organizer/{concertId}/orders")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Page<OrderDto>> getConcertOrders(
            @PathVariable Long concertId,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(concertService.getConcertOrders(concertId, pageable));
    }

    // 주문 상세 조회
    @GetMapping("/organizer/orders/{orderId}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrderDto> getOrderDetails(@PathVariable Long orderId) {
        return ResponseEntity.ok(concertService.getOrderDetails(orderId));
    }

    // 정책/가격 변경 이력 (현재는 현재 정책 리스트)
    @GetMapping("/organizer/{concertId}/policies/history")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<ConcertPolicyResDto>> getPolicyHistory(@PathVariable Long concertId) {
        return ResponseEntity.ok(concertService.getPolicyHistory(concertId));
    }

    @GetMapping("/organizer/{concertId}/prices/history")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<ConcertPolicyResDto>> getPriceHistory(@PathVariable Long concertId) {
        return ResponseEntity.ok(concertService.getPolicyHistory(concertId));
    }

    /**
     * 주최자 좌석 인사이트 화면용 집계 API
     * - concertId, scheduleId 모두 없으면 전체 공연 합산
     * - concertId만 있으면 특정 공연 전체 회차 합산
     * - scheduleId가 있으면 특정 회차 기준 집계
     */
    @GetMapping("/organizer/dashboard/seat-insights")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizerSeatInsightOverviewDto> getSeatInsightOverview(
            @AuthenticationPrincipal String principal,
            @RequestParam(required = false) Long concertId,
            @RequestParam(required = false) Long scheduleId
    ) {
        return ResponseEntity.ok(concertService.getSeatInsightOverview(principal, concertId, scheduleId));
    }

    /**
     * 주최자 좌석 인사이트 화면에서 사용할 공연/회차 선택 옵션 API
     * 프론트의 공연 셀렉트, 회차 셀렉트에 표시할 목록을 내려줌
     */
    @GetMapping("/organizer/dashboard/seat-insights/options")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<List<OrganizerScheduleOptionDto>> getSeatInsightScheduleOptions(
            @AuthenticationPrincipal String principal
    ) {
        return ResponseEntity.ok(concertService.getSeatInsightScheduleOptions(principal));
    }

    @GetMapping("/organizer/dashboard/seat-map-insights")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizerSeatMapInsightDto> getOrganizerSeatMapInsights(
            @AuthenticationPrincipal String principal,
            @RequestParam(required = false) Long concertId,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) Long orderId
    ) {
        OrganizerSeatMapSearchDto searchDto = OrganizerSeatMapSearchDto.builder()
                .concertId(concertId)
                .scheduleId(scheduleId)
                .orderId(orderId)
                .build();

        return ResponseEntity.ok(concertService.getOrganizerSeatMapInsights(principal, searchDto));
    }

    /**
     * 주최자 정산/리포트 화면용 집계 API
     */
    @GetMapping("/organizer/dashboard/reports")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<OrganizerSettlementReportDto> getSettlementReport(
            @AuthenticationPrincipal String principal,
            @RequestParam(defaultValue = "14") int days,
            // 좌석 인사이트와 동일하게 공연/회차 단위 필터를 지원
            @RequestParam(required = false) Long concertId,
            @RequestParam(required = false) Long scheduleId
    ) {
        return ResponseEntity.ok(concertService.getSettlementReport(principal, days, concertId, scheduleId));
    }

    @GetMapping("/organizer/dashboard/report-details")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Page<OrderDto>> getReportDetails(
            @AuthenticationPrincipal String principal,
            // @RequestParam 여러 개 대신 @ModelAttribute DTO 하나로 받기
            @ModelAttribute OrganizerReportSearchDto searchDto,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        // 서비스에도 DTO를 그대로 전달합니다.
        return ResponseEntity.ok(concertService.getOrganizerReportDetails(principal, searchDto, pageable));
    }
}
