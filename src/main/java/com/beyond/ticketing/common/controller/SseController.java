package com.beyond.ticketing.common.controller;

import com.beyond.ticketing.common.register.SseEmitterRegistry;
import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping("/sse")
public class SseController {
    /* *********************** DI 주입 *********************** */
    private final SseEmitterRegistry sseEmitterRegistry;
    private final MemberRepository memberRepository;
    private final SseAlarmService sseAlarmService;

    @Autowired
    public SseController(SseEmitterRegistry sseEmitterRegistry, MemberRepository memberRepository, SseAlarmService sseAlarmService) {
        this.sseEmitterRegistry = sseEmitterRegistry;
        this.memberRepository = memberRepository;
        this.sseAlarmService = sseAlarmService;
    }

    @GetMapping(value = "/connect", produces = "text/event-stream")
    public SseEmitter connect(@AuthenticationPrincipal String email) throws IOException {
        log.info("SSE connect request: {}", email);
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("Member not found"));

        Long id = member.getId();
        // 유효시간을 일단 30분으로 설정 (브라우저 재연결 테스트용)
        SseEmitter sseEmitter = new SseEmitter(30 * 60 * 1000L); 
        sseEmitterRegistry.addSseEmitter(id, sseEmitter);

        sseEmitter.onCompletion(() -> sseEmitterRegistry.removeSseEmitter(id));
        sseEmitter.onTimeout(() -> sseEmitterRegistry.removeSseEmitter(id));
        sseEmitter.onError((e) -> sseEmitterRegistry.removeSseEmitter(id));

        // 최초 연결 시 데이터를 보내야 연결이 유지됨
        sseEmitter.send(SseEmitter.event()
                .name("connect")
                .data("연결완료 (memberId: " + id + ")"));
        
        return sseEmitter;
    }

    // 테스트용 알림 발송 API (프론트 연동 테스트용)
    @GetMapping("/test-send")
    public String testSend(@AuthenticationPrincipal String email) {
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("Member not found"));
        
        // 현재 로그인한 나에게 'payment' 타입으로 테스트 알림 전송
        sseAlarmService.sendPaymentNotification(member.getId(), "테스트 실시간 알림입니다! (memberId: " + member.getId() + ")");
        
        return "발송 시도 완료 (memberId: " + member.getId() + ")";
    }

    @GetMapping("/disconnect")
    public void disconnect(@AuthenticationPrincipal String email) {
        log.info("SSE disconnect request: {}", email);
        Member member = memberRepository.findByEmailAndDelYn(email, Member.DEL_YN_NO)
                .orElseThrow(() -> new EntityNotFoundException("Member not found"));
        sseEmitterRegistry.removeSseEmitter(member.getId());
    }
}