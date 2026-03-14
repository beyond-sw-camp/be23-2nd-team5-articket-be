package com.beyond.ticketing.concert.service;

import com.beyond.ticketing.concert.domain.ConcertPolicy;
import com.beyond.ticketing.concert.domain.PolicyType;
import com.beyond.ticketing.concert.repository.ConcertPolicyRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConcertPolicyResolverService {

    private static final int DEFAULT_PURCHASE_LIMIT = 2;
    private static final Duration POLICY_CACHE_TTL = Duration.ofMinutes(10);
    private static final String PURCHASE_LIMIT_CACHE_PREFIX = "concert:policy:purchase-limit:";

    private final ConcertPolicyRepository concertPolicyRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 공연별 구매 가능 최대 수량을 조회
     * 1. 먼저 Redis 캐시 조회
     * 2. 캐시에 없으면 DB 조회
     * 3. DB 결과를 다시 Redis에 적재
     * 이렇게 하면 인기 공연의 좌석 선점이 몰려도
     * policy 테이블을 매번 읽지 않아 DB 부하 줄임
     */
    public int resolvePurchaseLimit(Long concertId) {
        String cacheKey = PURCHASE_LIMIT_CACHE_PREFIX + concertId;

        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                return Integer.parseInt(cached);
            } catch (NumberFormatException e) {
                log.warn("Invalid cached purchase limit. concertId={}, value={}", concertId, cached);
                stringRedisTemplate.delete(cacheKey);
            }
        }

        int resolvedLimit = concertPolicyRepository.findByConcertIdAndType(concertId, PolicyType.PURCHASE_LIMIT)
                .map(this::extractPurchaseLimit)
                .filter(limit -> limit > 0)
                .orElse(DEFAULT_PURCHASE_LIMIT);

        stringRedisTemplate.opsForValue().set(
                cacheKey,
                String.valueOf(resolvedLimit),
                POLICY_CACHE_TTL
        );

        return resolvedLimit;
    }

    /**
     * 정책 JSON 예시:
     * {"maxQuantity":4}
     *
     * 프론트/관리자 정책 저장 포맷이 다를 수 있어서
     * 여러 후보 키를 유연하게 지원해두면 운영이 편함
     */
    private int extractPurchaseLimit(ConcertPolicy policy) {
        try {
            JsonNode root = objectMapper.readTree(policy.getConfig());

            if (root.has("maxQuantity")) {
                return root.get("maxQuantity").asInt(DEFAULT_PURCHASE_LIMIT);
            }
            if (root.has("limit")) {
                return root.get("limit").asInt(DEFAULT_PURCHASE_LIMIT);
            }
            if (root.has("maxCount")) {
                return root.get("maxCount").asInt(DEFAULT_PURCHASE_LIMIT);
            }

            return DEFAULT_PURCHASE_LIMIT;
        } catch (Exception e) {
            log.warn("Failed to parse purchase limit policy. policyId={}, config={}",
                    policy.getId(), policy.getConfig(), e);
            return DEFAULT_PURCHASE_LIMIT;
        }
    }

    /**
     * 관리자 정책 수정 시 캐시 무효화 용도.
     * 정책 변경 API에서 함께 호출하면 즉시 반영
     */
    @Transactional
    public void evictPurchaseLimitCache(Long concertId) {
        stringRedisTemplate.delete(PURCHASE_LIMIT_CACHE_PREFIX + concertId);
    }
}
