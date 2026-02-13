package com.beyond.ticketing.common.configs;


import com.beyond.ticketing.seat.listener.SeatHoldExpireListener;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.util.Set;

@Configuration
public class RedisConfig {
    @Value("${spring.redis.host}")
    private String host;
    @Value("${spring.redis.port}")
    private int port;

    @Bean
    //Redis 이벤트 수신용 컨테이너를 생성
    public RedisMessageListenerContainer redisMessageListenerContainer(
            @Qualifier("seatHoldInventory") RedisConnectionFactory redisconnectionFactory, SeatHoldExpireListener seatHoldExpireListener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(redisconnectionFactory);

        // 만료 이벤트만 구독
        //시스템 채널 → __로 시작, DB 1에서 만료 → @1, expired → TTL 만료
        container.addMessageListener(seatHoldExpireListener, new PatternTopic("__keyevent@1__:expired"));
        return container;
    }

    @Bean
    @Qualifier("rtInventory")
    public RedisConnectionFactory redisConnectionFactory(){
        RedisStandaloneConfiguration configuration = new RedisStandaloneConfiguration();
        configuration.setHostName(host);
        configuration.setPort(port);
        configuration.setDatabase(0);
        return new LettuceConnectionFactory(configuration);
    }
    @Bean
    @Qualifier("rtInventory")
    public RedisTemplate<String, String> redisTemplate(@Qualifier("rtInventory") RedisConnectionFactory redisConnectionFactory){
        RedisTemplate<String, String> redisTemplate = new RedisTemplate<>();
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setValueSerializer(new StringRedisSerializer());
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        return redisTemplate;
    }

    @Bean
    @Qualifier("seatHoldInventory")
    public RedisConnectionFactory seatRedisConnectionFactory() {
        RedisStandaloneConfiguration configuration = new RedisStandaloneConfiguration();
        configuration.setHostName(host);
        configuration.setPort(port);
        configuration.setDatabase(1);
        return new LettuceConnectionFactory(configuration);
    }

    // 좌석 선점용 redis 템플릿(순수 문자열 구조)
    @Bean
    public StringRedisTemplate stringRedisTemplate(@Qualifier("seatHoldInventory") RedisConnectionFactory redisConnectionFactory){
        return new StringRedisTemplate(redisConnectionFactory);
    }

}
//★로컬에서 실행시 반드시 한번씩 필요
//Redis 만료 이벤트를 받으려면
//레디스실행후 파워셀에 명령어 실행 : CONFIG SET notify-keyspace-events Ex
//이거 한 번은 반드시 필요하다 (Redis TTL 만료를 서버가 감지해서 DB 좌석 상태를 되돌리기 위해 필요)

