package com.beyond.ticketing.common.configs;


import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;


@Configuration
//STOMP 기반 WebSocket 사용 선언
@EnableWebSocketMessageBroker
//STOMP 기반 메시지 브로커 impl (WebSocket + STOMP 관련 설정을 직접 정의)
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        //클라이언트 접속 주소 설정
        registry.addEndpoint("/ws-seatHold") //실시간 통신을 여는 URL
                .setAllowedOriginPatterns("*")  //CORS 허용(개발중 *, 운영은 front 화면만)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        //메시지 라우팅 규칙 설정
        registry.setApplicationDestinationPrefixes("/app");
        //topic은 브로드캐스트 채널, queue는 1:1 채널 (STOMP 주소 체계)
        registry.enableSimpleBroker("/topic", "/queue");
    }
}