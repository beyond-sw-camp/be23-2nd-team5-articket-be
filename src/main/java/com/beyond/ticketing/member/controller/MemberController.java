package com.beyond.ticketing.member.controller;
import com.beyond.ticketing.common.auth.JwtTokenProvider;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.dtos.MemberCreateDto;
import com.beyond.ticketing.member.dtos.MemberLoginDto;
import com.beyond.ticketing.member.dtos.MemberLoginResDto;
import com.beyond.ticketing.member.dtos.RefreshTokenDto;
import com.beyond.ticketing.member.service.MemberService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/member")
public class MemberController {
    private final MemberService memberService;
    private final JwtTokenProvider jwtTokenProvider;
    @Autowired
    public MemberController(MemberService memberService, JwtTokenProvider jwtTokenProvider) {
        this.memberService = memberService;
        this.jwtTokenProvider = jwtTokenProvider;
    }
    //nickname, email, password, phonenumber를 json으로 받아와서 멤버생성후 id를 return
    @PostMapping("/create")
    public ResponseEntity<?> create(@RequestBody @Valid MemberCreateDto dto){
        Long id = memberService.save(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }
    //email, password를 json으로 받아와서 로그인
    @PostMapping("/doLogin")
    public MemberLoginResDto login(@RequestBody MemberLoginDto dto){
        Member member = memberService.login(dto);
        String accessToken = jwtTokenProvider.createToken(member);
        String refreshToken = jwtTokenProvider.createTokenRt(member);
        return MemberLoginResDto.builder()
                .access_token(accessToken)
                .refresh_token(refreshToken).build();
    }
    //refreshToken을 json으로 받아와서 accessToken생성
    @PostMapping("/refresh-at")
    public MemberLoginResDto refreshAt(@RequestBody RefreshTokenDto dto){
        Member member = jwtTokenProvider.validateRt(dto.getRefreshToken());
        String accessToken = jwtTokenProvider.createToken(member);
        return MemberLoginResDto.builder()
                .access_token(accessToken)
                .refresh_token(null).build();
    }
}