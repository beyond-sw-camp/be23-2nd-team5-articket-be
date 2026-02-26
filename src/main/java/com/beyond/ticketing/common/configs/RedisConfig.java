package com.beyond.ticketing.common.configs;


import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.seat.listener.SeatHoldExpireListener;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {
    @Value("${spring.redis.host}")
    private String host;
    @Value("${spring.redis.port}")
    private int port;

    /* *********************** Redis *********************** */
    /**
     * 서버 시작 시 Redis keyspace 만료 이벤트 자동 활성화
     * Ex: E=keyevent 알림, x=expired(만료) 이벤트
     * 이 설정이 없으면 TTL 만료 감지 전체가 동작하지 않음
     */
    @Bean
    public ApplicationRunner seatHoldRedisKeyspaceNotificationConfigurer(
            @Qualifier("seatHoldInventory") RedisConnectionFactory seatHoldConnectionFactory) {
        return args -> {
            try (RedisConnection conn = seatHoldConnectionFactory.getConnection()) {
                conn.serverCommands().setConfig("notify-keyspace-events", "Ex");
            }
        };
    }

    @Bean
    //Redis 이벤트 수신용 컨테이너를 생성
    public RedisMessageListenerContainer seatHoldRedisMessageListenerContainer(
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

    /* *********************** SSE PUB/SUB 세팅 *********************** */
    // 연결 빈객체
    @Bean
    @Qualifier("ssePubSub")
    public RedisConnectionFactory ssePubSubConnectionFactory() {
        RedisStandaloneConfiguration configuration = new RedisStandaloneConfiguration();
        configuration.setHostName(host);
        configuration.setPort(port);
        return new LettuceConnectionFactory(configuration);
    }

    // 템플릿 빈객체
    @Bean
    @Qualifier("ssePubSub")
    public RedisTemplate<String, String> redisSsePubSubTemplate(@Qualifier("ssePubSub") RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, String> redisTemplate = new RedisTemplate<>();
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setValueSerializer(new StringRedisSerializer());
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        return redisTemplate;
    }

    // redis 리스너(subscribe) 객체
    @Bean
    @Qualifier("ssePubSub")
    public RedisMessageListenerContainer sseRedisMessageListenerContainer(@Qualifier("ssePubSub") RedisConnectionFactory redisConnectionFactory, @Qualifier("ssePubSub") MessageListenerAdapter messageListenerAdapter) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(redisConnectionFactory);
        container.addMessageListener(messageListenerAdapter, new PatternTopic("sse-alarm-channel"));
        return container;
    }

    // redis에서 수신된 메시지를 처리하는 객체
    @Bean
    @Qualifier("ssePubSub")
    public MessageListenerAdapter messageListenerAdapter(SseAlarmService sseAlarmService) {
        return new MessageListenerAdapter(sseAlarmService, "onMessage");
    }
}

