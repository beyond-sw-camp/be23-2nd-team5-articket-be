package com.beyond.ticketing.member.controller;
import com.beyond.ticketing.common.auth.JwtTokenProvider;
import com.beyond.ticketing.concert.service.UserConcertService;
import com.beyond.ticketing.concert.service.RecommendationService;
import com.beyond.ticketing.concert.dtos.InterestConcertResDto;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.domain.SocialType;
import com.beyond.ticketing.member.dtos.*;
import com.beyond.ticketing.concert.dtos.ConcertOrganizerListDto;
import com.beyond.ticketing.member.dtos.Inicis.InicisResDto;
import com.beyond.ticketing.member.dtos.Inicis.ProfileDto;
import com.beyond.ticketing.member.dtos.SNSLogin.*;
import com.beyond.ticketing.member.service.GoogleService;
import com.beyond.ticketing.member.service.InicisService;
import com.beyond.ticketing.member.service.KakaoService;
import com.beyond.ticketing.member.service.MemberService;
import com.beyond.ticketing.payment.dtos.OrderDto;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("")
public class MemberController {
    private final MemberService memberService;
    private final JwtTokenProvider jwtTokenProvider;
    private final GoogleService googleService;
    private final KakaoService kakaoService;
    private final InicisService inicisService;
    private final UserConcertService userConcertService;
    private final RecommendationService recommendationService;

    @Autowired
    public MemberController(MemberService memberService, JwtTokenProvider jwtTokenProvider, GoogleService googleService, KakaoService kakaoService, InicisService inicisService, UserConcertService userConcertService, RecommendationService recommendationService) {
        this.memberService = memberService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.googleService = googleService;
        this.kakaoService = kakaoService;
        this.inicisService = inicisService;
        this.userConcertService = userConcertService;
        this.recommendationService = recommendationService;
    }
    //name, email, password, phonenumber를 json으로 받아와서 멤버생성후 id를 return
    @PostMapping("/member/create")
    public ResponseEntity<?> create(@RequestBody @Valid MemberCreateDto dto){
        Long id = memberService.save(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }
    //email, password를 json으로 받아와서 로그인
    @PostMapping("/member/doLogin")
    public MemberLoginResDto login(@RequestBody MemberLoginDto dto){
        Member member = memberService.login(dto);
        String accessToken = jwtTokenProvider.createToken(member);
        String refreshToken = jwtTokenProvider.createTokenRt(member);
        return MemberLoginResDto.builder()
                .access_token(accessToken)
                .refresh_token(refreshToken).build();
    }
    //refreshToken을 json으로 받아와서 accessToken생성
    @PostMapping("/member/refresh-at")
    public MemberLoginResDto refreshAt(@RequestBody RefreshTokenDto dto){
        Member member = jwtTokenProvider.validateRt(dto.getRefreshToken());
        String accessToken = jwtTokenProvider.createToken(member);
        return MemberLoginResDto.builder()
                .access_token(accessToken)
                .refresh_token(null).build();
    }
    //프론트에서 인가코드를 받아 토큰을 돌려준다. (redirect uri포함)
    @PostMapping("/member/google/doLogin")
    public MemberLoginResDto googleLogin(@RequestBody RedirectDto redirectDto){
//        구글에서 accesstoken 발급 만료시간, 토큰타입 등도 줌
        AccessTokenDto accessTokenDto = googleService.getAccessToken(redirectDto.getCode());
//        사용자정보 얻기 sub(id), email값
        GoogleProfileDto googleProfileDto = googleService.getGoogleProfile(accessTokenDto.getAccess_token());
        Member member = memberService.getMemberBySocialId(googleProfileDto.getSub());
//        회원가입이 되어있지 않다면 회원가입하거나 통합 혹은 다른 서비스 로그인회원이라면
        if(redirectDto.isMerge()){//다른 서비스 로그인 회원
            member = memberService.mergeSocial(googleProfileDto.getEmail());
        }
        else if(member==null){
            member = memberService.createOauth(googleProfileDto.getSub(),googleProfileDto.getEmail(), SocialType.GOOGLE);
        }
//        회원가입이 되어있는 회원이라면 토큰발급(우리서버 로그인)
        String accessToken = jwtTokenProvider.createToken(member);
        String refreshToken = jwtTokenProvider.createTokenRt(member);
        return MemberLoginResDto.builder()
                .access_token(accessToken)
                .refresh_token(refreshToken).build();
    }
    @PostMapping("/member/kakao/doLogin")
    public MemberLoginResDto kakaoLogin(@RequestBody RedirectDto redirectDto){
        AccessTokenDto accessTokenDto = kakaoService.getAccessToken(redirectDto.getCode());
        KakaoProfileDto kakaoProfileDto = kakaoService.getKakaoProfile(accessTokenDto.getAccess_token());
        Member member = memberService.getMemberBySocialId(kakaoProfileDto.getId());
        if(redirectDto.isMerge()){
            member = memberService.mergeSocial(kakaoProfileDto.getKakao_account().getEmail());
        }
        else if(member==null){
            member = memberService.createOauth(kakaoProfileDto.getId(),
                        kakaoProfileDto.getKakao_account().getEmail(), SocialType.KAKAO);
        }
        String accessToken = jwtTokenProvider.createToken(member);
        String refreshToken = jwtTokenProvider.createTokenRt(member);
        return MemberLoginResDto.builder()
                .access_token(accessToken)
                .refresh_token(refreshToken).build();
    }
    @PostMapping("/member/merge-social")
    public ResponseEntity<?> mergeSocial(@AuthenticationPrincipal String email){
        memberService.mergeSocial(email);
        return ResponseEntity.status(HttpStatus.OK).body(null);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/member/{id}")//회원상세조회
    public MemberDetailDto findById(@PathVariable Long id){
        return memberService.findById(id);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/users")//회원목록조회
    public Page<MemberDetailDto> findAll(@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
                                         @ModelAttribute MemberDetailDto searchDto){
        return memberService.findAll(pageable,searchDto);
    }

    /* ******************* ADMIN: ORGANIZER APPROVAL ******************* */
    // 주최자 신청 대기 목록 조회
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/pending-organizers")
    public ResponseEntity<Page<MemberDetailDto>> getPendingOrganizers(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<MemberDetailDto> pendingList = memberService.getPendingOrganizers(pageable);
        return ResponseEntity.ok(pendingList);
    }

    // 주최자 승인
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/organizer-requests/{id}/approve")
    public ResponseEntity<Void> approveOrganizer(@PathVariable Long id) {
        memberService.approveOrganizer(id);
        return ResponseEntity.ok().build();
    }

    // 주최자 거절
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/organizer-requests/{id}/reject")
    public ResponseEntity<Void> rejectOrganizer(@PathVariable Long id) {
        memberService.rejectOrganizer(id);
        return ResponseEntity.ok().build();
    }

    /* ******************* USER: REQUEST ORGANIZER ******************* */
    @PostMapping("/users/requestOrganizer")//공연자 회원가입 승인요청 (기존 유저가 신청할 경우)
    public ResponseEntity<Void> requestOrganizer(){
        memberService.requestOrganizer();
        return ResponseEntity.ok().build();
    }
    @PostMapping("/member/inicis")//본인인증 인증코드를 프론트에서 받아 정보를 꺼내와 본인인증확인하기
    public void inicis(@RequestBody InicisResDto inicisResDto){
        ProfileDto profileDto = inicisService.getProfile(inicisResDto.getIdentityVerificationId());
        memberService.updateProfile(profileDto);
    }
    //인증된 사용자인지 조회
    @GetMapping("/member/isVerified")
    public void isVerified(){
        memberService.isVerified();
    }
    //내정보조회
    @GetMapping("/users/me")
    public MemberDetailDto myInfo(@AuthenticationPrincipal String email){
        return memberService.findByEmail(email);
    }
    //내주문조회
    @GetMapping("/users/me/orders")
    public Page<OrderDto> myOrders(@PageableDefault(size=10, sort="id", direction = Sort.Direction.DESC) Pageable pageable, @RequestParam(required = false, defaultValue = "0") Integer period, @AuthenticationPrincipal String email){
        return memberService.orders(pageable,period,email);
    }

    @PatchMapping("/users/me")
    public ResponseEntity<Void> updateMyInfo(@RequestBody MemberUpdateDto dto) {
        memberService.updateMyInfo(dto);
        return ResponseEntity.ok().build();
    }
    // 탈퇴
    @DeleteMapping("/users/me")
    public ResponseEntity<Void> deleteMyAccount() {
        memberService.deleteMyAccount();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users/me/preferences/genres")
    public ResponseEntity<List<GenreStatDto>> getGenreStats() {
        return ResponseEntity.ok(memberService.getGenreStats());
    }

    @GetMapping("/users/me/activities/recent")
    public ResponseEntity<Page<ActivityDto>> getRecentActivities(@PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(memberService.getRecentActivities(pageable));
    }

    @GetMapping("/users/me/orders/reviewable")
    public ResponseEntity<Page<OrderDto>> getReviewableOrders(
            @AuthenticationPrincipal String email,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(userConcertService.getReviewableOrders(email, pageable));
    }

    @GetMapping("/users/me/interests/schedules")
    public ResponseEntity<Page<InterestConcertResDto>> getInterestSchedules(
            @AuthenticationPrincipal String email,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(recommendationService.getInterestConcerts(email, pageable));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/users/{id}/concerts")
    public ResponseEntity<Page<ConcertOrganizerListDto>> getMemberConcerts(
            @PathVariable Long id,
            @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(memberService.getConcertsByMember(id, pageable));
    }
}