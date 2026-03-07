package com.beyond.ticketing.payment.service;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.*;
import com.beyond.ticketing.payment.dtos.*;
import com.beyond.ticketing.payment.repository.CancellationRepository;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.payment.repository.PaymentRepository;
import com.beyond.ticketing.payment.repository.PaymentTransactionRepository;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatStatus;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class PaymentService {
    @Value("${portone.secret}")
    String portoneApiSecret;
    private final PaymentRepository paymentRepository;
    private final MemberRepository memberRepository;
    private final OrderRepository orderRepository;
    private final SeatRepository seatRepository;
    private final RestClient restClient;
    private final CancellationRepository cancellationRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final StringRedisTemplate stringRedisTemplate;

    @Autowired
    public PaymentService(PaymentRepository paymentRepository, MemberRepository memberRepository, OrderRepository orderRepository, SeatRepository seatRepository, RestClient restClient, CancellationRepository cancellationRepository, PaymentTransactionRepository paymentTransactionRepository, StringRedisTemplate stringRedisTemplate) {
        this.paymentRepository = paymentRepository;
        this.memberRepository = memberRepository;
        this.orderRepository = orderRepository;
        this.seatRepository = seatRepository;
        this.restClient = restClient;
        this.cancellationRepository = cancellationRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public Long create(OrderCreateDto dto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("사용자가 없습니다."));
        //레디스에서 선점된 좌석인지 확인
//        String countKey = "member:" + member.getId() + ":holdCount";
//        String str = stringRedisTemplate.opsForValue().get(countKey);
        for (Long seatId : dto.getSeats()) {
            String key = "seat:hold:" + seatId + ":" + member.getId();
            String value = stringRedisTemplate.opsForValue().get(key);
            System.out.println(value);
            if (value == null) {
                throw new IllegalArgumentException("선점된 좌석이 아닙니다.");
            }
            Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new EntityNotFoundException("좌석이 없습니다."));
        }
        Ordering ordering = Ordering.builder()
                .member(member)
                .build();
        List<OrderDetail> orderList = ordering.getOrderList();
        Long amount = 0L;
        for (Long seatId : dto.getSeats()) {
            Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new EntityNotFoundException("좌석이 없습니다"));
            amount += seat.getPrice();
            OrderDetail od = OrderDetail.builder()
                    .seat(seat)
                    .order(ordering)
                    .build();
            orderList.add(od);
        }
        ordering.updateAmount(amount);
        orderRepository.save(ordering);
        return ordering.getId();
    }

    public OrderDto findById(Long id) {
        Ordering order = orderRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("엔티티가 없습니다."));
        Long amount = 0L;
        List<OrderSeatDetailDto> dtoList = new ArrayList<>();
        for (OrderDetail orderDetail : order.getOrderList()) {
            amount += orderDetail.getSeat().getPrice();
            Seat seat = orderDetail.getSeat();
            String seatDefName = "" + seat.getSeatDefinition().getSeatSection().getName()
                    + seat.getSeatDefinition().getRowNo()
                    + seat.getSeatDefinition().getSeatNo();
            OrderSeatDetailDto dto = OrderSeatDetailDto.builder()
                    .id(seat.getId())
                    .price(seat.getPrice())
                    .seatDefName(seatDefName)
                    .status(seat.getSeatStatus())
                    .version(seat.getVersion())
                    .build();
            dtoList.add(dto);
        }
        Payment payment = paymentRepository.findByOrder(order).orElse(null);
        System.out.println(payment);
        return OrderDto.builder()
                .scheduleDate(order.getScheduleDate())
                .concertName(order.getConcertName())
                .venueName(order.getVenueName())
                .concertUrl(order.getConcertUrl())
                .amount(amount)
                .seatDetails(dtoList)
                .createdAt(order.getCreated_time().toString())
                .status(order.getStatus())
                .paymentId(payment == null ? null : payment.getPaymentId())
                .build();
    }

    public PaymentDetailDto getDetails(String paymentId) {
        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        //서버 투 서버 get요청 보내기
        String url = "https://api.portone.io/payments/" + paymentId;
        ResponseEntity<PaymentDetailDto> response = restClient.get()
                .uri(url)
                .header("Authorization", "PortOne " + portoneApiSecret)
                .retrieve()
                .toEntity(PaymentDetailDto.class);
        return response.getBody();
    }

    public void verificateAndUpdate(PaymentDetailDto dto, String paymentId, Long orderId) {
        if (!"PAID".equals(dto.getStatus())) {
            throw new RuntimeException("결제가 완료되지 않은 상태입니다.");
        }
        Ordering order = orderRepository.findById(orderId).orElseThrow(() -> new EntityNotFoundException("주문이 없습니다."));
        if (Long.parseLong(dto.getAmount().getTotal()) != order.getAmount() + order.getOrderList().size() * 2000) {//예매수수료
            throw new RuntimeException("금액 변조가능성이 있습니다.");
        }
        //결제완료 업데이트
        order.updateStatus(OrderStatus.PAID);//ordering상태 PAID로 변경
        List<OrderDetail> list = order.getOrderList();
        Long orderMemberId = order.getMember().getId();
        for (OrderDetail od : list) {
            Seat seat = od.getSeat();
            seat.updateStatus(SeatStatus.SOLD);//seat상태 SOLD로 변경

            // 결제 성공 직후 선점 Redis 키 즉시 정리 (TTL 만료 대기 제거)
            Long seatId = seat.getId();
            Long scheduleId = seat.getSchedule().getId();
            String holdKey = "seat:hold:" + seatId + ":" + orderMemberId;
            String takenKey = "seat:taken:" + seatId;
            String memberSetKey = "member:" + orderMemberId + ":holds:" + scheduleId;

            stringRedisTemplate.delete(holdKey);
            stringRedisTemplate.delete(takenKey);
            stringRedisTemplate.opsForSet().remove(memberSetKey, seatId.toString());

            Long remain = stringRedisTemplate.opsForSet().size(memberSetKey);
            if (remain != null && remain == 0) {
                stringRedisTemplate.delete(memberSetKey);
            }
        }
        //결제정보 저장
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("회원이 없습니다"));
        Payment payment = paymentRepository.save(Payment.builder().order(order)
                .paymentId(paymentId).member(member).amount(order.getAmount()).build());

        if (!paymentTransactionRepository.existsByPayment_IdAndTransactionType(
                payment.getId(), PaymentTransactionType.PAYMENT_CONFIRMED
        )) {
            paymentTransactionRepository.save(PaymentTransaction.builder()
                    .payment(payment)
                    .transactionType(PaymentTransactionType.PAYMENT_CONFIRMED)
                    .amount(order.getAmount())
                    .pgTransactionId(paymentId)
                    .reason("결제 승인 완료")
                    .build());
        }
    }

    /**
     * 실제 취소를 실행하지 않고, 취소 수수료와 환불 예정 금액만 미리 계산
     * 프론트에서 “예상 수수료 / 환불 예정 금액”을 보여줄 때 쓰는 메서드
     */
    public CancelPreviewDto previewCancel(CancelDto dto) {
        Payment payment = paymentRepository.findByPaymentId(dto.getPaymentId())
                .orElseThrow(() -> new EntityNotFoundException("주문한 이력을 찾을 수 없습니다."));
        // 결제에 연결된 주문 조회
        Ordering order = payment.getOrder();

        //요청한 좌석들이 실제 취소 가능한 좌석인지 검증
        validateCancelableSeats(order, dto.getSeatList());

        //취소 대상 좌석 금액 합계 계산
        long originalAmount = calculateCancelTargetAmount(order, dto.getSeatList());
        LocalDateTime scheduleDateTime = LocalDateTime.parse(order.getScheduleDate());
        //공연일까지 남은 일수 계산
        long daysUntilSchedule = ChronoUnit.DAYS.between(
                LocalDateTime.now().toLocalDate(),
                scheduleDateTime.toLocalDate()
        );

        if (daysUntilSchedule <= 0) {
            throw new IllegalArgumentException("관람 당일 취소는 불가합니다.");
        }

        //취소 수수료 계산
        long cancellationFee = calculateCancellationFee(originalAmount, daysUntilSchedule);
        //환불 예정 금액 계산
        long refundAmount = Math.max(originalAmount - cancellationFee, 0L);

        return CancelPreviewDto.builder()
                .paymentId(dto.getPaymentId())
                .originalAmount(originalAmount)
                .cancellationFee(cancellationFee)
                .refundAmount(refundAmount)
                .daysUntilSchedule(daysUntilSchedule)
                .cancelable(true)
                .build();
    }


    public CancelResDto cancel(CancelDto dto) {
        //취소 가능한 상태라면
        if (isPosssible(dto)) {
            //주문 취소
            ResponseEntity<CancelResDto> response = restClient.post()
                    .uri("https://api.portone.io/payments/{paymentId}/cancel", dto.getPaymentId())
                    .header("Authorization", "PortOne " + portoneApiSecret)
                    .header("Content-Type", "application/json")
                    .body(dto)
                    .retrieve()
                    .toEntity(CancelResDto.class);
            return response.getBody();
        } else {
            throw new IllegalArgumentException("취소 불가능합니다");
        }
    }

    public void verificateCancellationAndUpdate(CancelResDto resDto, CancelDto dto) {
        //취소에 대한 검증 후 db에 저장
        if (!"SUCCEEDED".equals(resDto.getCancellation().getStatus())) {
            throw new RuntimeException("취소가 완료되지 않은 상태입니다.");
        }
        Payment payment = paymentRepository.findByPaymentId(dto.getPaymentId()).orElseThrow(() -> new EntityNotFoundException("주문이 없습니다."));
        Ordering order = payment.getOrder();
        //취소완료 업데이트
        for (Long seatId : dto.getSeatList()) {
            Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new EntityNotFoundException("좌석이 존재하지 않습니다."));
            seat.updateStatus(SeatStatus.AVAILABLE);
        }
        List<OrderDetail> orderList = order.getOrderList();
        boolean isRefunded = false;
        for (OrderDetail od : orderList) {
            if (!od.getSeat().getSeatStatus().equals(SeatStatus.AVAILABLE)) {
                isRefunded = true;
                break;
            }
        }
        if (isRefunded) {//부분환불이라면
            order.updateStatus(OrderStatus.REFUNDED);//ordering상태 REFUNDED로 변경
        } else {//전체환불이라면
            order.updateStatus(OrderStatus.CANCELED);//ordering상태 CANCELED로 변경
        }
        //취소정보 저장
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("회원이 없습니다"));
        cancellationRepository.save(Cancellation.builder()
                .payment(payment).amount(dto.getAmount()).pgCancellationId(resDto.getCancellation().getPgCancellationId()).build());
    }

    //취소가능한 상태인지여부확인
    public boolean isPosssible(CancelDto dto) {
        boolean isPossible = true;
        //주문취소 가능날짜인지 확인

        //해당 주문의 좌석인지 확인
        Long amount = 0L;
        Payment payment = paymentRepository.findByPaymentId(dto.getPaymentId()).orElseThrow(() -> new EntityNotFoundException("주문이 없습니다."));
        Ordering order = payment.getOrder();
        if (!order.getStatus().equals(OrderStatus.CANCELED)) {
            List<OrderDetail> orderList = order.getOrderList();
            List<Long> cancelSeatList = dto.getSeatList();
            for (Long seatId : cancelSeatList) {
                boolean isIn = false;
                for (OrderDetail od : orderList) {
                    //취소하려는 좌석 주문의 좌석인지 확인
                    Seat seat = od.getSeat();
                    if (seatId.equals(seat.getId()) && seat.getSeatStatus().equals(SeatStatus.SOLD)) {
                        amount += seat.getPrice();
                        isIn = true;
                        break;
                    }
                }
                if (isIn == false) {
                    throw new RuntimeException("주문의 좌석이 아닙니다.");
                }
            }
        } else {
            throw new RuntimeException("이미 취소된 주문입니다.");
        }
        //취소금액과 일치하는지 확인
        if (!amount.equals(dto.getAmount())) {
            throw new RuntimeException("금액변조 가능성이 있습니다.");
        }
        return isPossible;
    }

    /**
     * 사용자가 취소하려는 좌석들의 금액 합계를 계산
     * 이 값이 “원래 취소 대상 금액(originalAmount)”
     *
     * 각 좌석이 실제 주문에 포함되어 있는지,
     * 그리고 현재 SOLD 상태인지 함께 검증
     * 조건에 맞지 않는 좌석이 있으면 예외를 발생
     */
    private long calculateCancelTargetAmount(Ordering order, List<Long> cancelSeatList) {
        long amount = 0L;
        for (Long seatId : cancelSeatList) {
            boolean included = false;
            for (OrderDetail od : order.getOrderList()) {
                Seat seat = od.getSeat();
                if (seatId.equals(seat.getId()) && seat.getSeatStatus().equals(SeatStatus.SOLD)) {
                    amount += seat.getPrice();
                    included = true;
                    break;
                }
            }
            if (!included) {
                throw new RuntimeException("결제한 좌석이 아닙니다.");
            }
        }
        return amount;
    }

    /**
     * 이미 취소된 주문인지 확인하고,
     * 요청한 좌석이 실제 주문에 포함되어 취소 가능한 좌석인지 검증
     *
     * calculateCancelTargetAmount()는 금액 합산뿐 아니라
     * 주문 좌석 여부와 SOLD 상태까지 함께 검증하므로 여기서 재사용
     */
    private void validateCancelableSeats(Ordering order, List<Long> cancelSeatList) {
        if (order.getStatus().equals(OrderStatus.CANCELED)) {
            throw new RuntimeException("이미 취소된 예매건 입니다.");
        }
        //취소 대상 원금 계산
        calculateCancelTargetAmount(order, cancelSeatList);
    }

    /**
     * 정책에 따라 취소 수수료를 계산
     * 7일 이상 남음: 0원
     * 3~6일 남음: 10%
     * 1~2일 남음: 20%
     * 당일: 예외 발생
     */
    private long calculateCancellationFee(long amount, long daysUntilSchedule) {
        if (daysUntilSchedule >= 7) {
            return 0L;
        }
        if (daysUntilSchedule >= 3) {
            return floorToTen(amount * 0.1d);
        }
        if (daysUntilSchedule >= 1) {
            return floorToTen(amount * 0.2d);
        }
        throw new IllegalArgumentException("관람 당일 취소는 불가합니다.");
    }

    /**
     *수수료 계산 결과를 10원 단위 절사 처리
     * 1234원 → 1230원
     * 1999원 → 1990원
     */
    private long floorToTen(double amount) {
        return ((long) Math.floor(amount / 10.0d)) * 10L;
    }


    public Page<OrderDto> findAll(Pageable pageable, OrderSearchDto dto) {
        Specification<Ordering> specification = new Specification<Ordering>() {
            @Override
            public Predicate toPredicate(Root<Ordering> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> predicateList = new ArrayList<>();
                // 1. Ordering과 Member를 조인합니다.
                query.distinct(true);
                Join<Ordering, Member> memberJoin = root.join("member", JoinType.INNER);
                if (dto.getMemberId() != null) {
                    predicateList.add(criteriaBuilder.equal(memberJoin.get("id"), dto.getMemberId()));
                }
                if (dto.getSchedule() != null) {
                    // Ordering → orderList → seat → schedule → id 경로로 조인
                    Join<Ordering, OrderDetail> orderDetailJoin = root.join("orderList", JoinType.INNER);
                    Join<OrderDetail, Seat> seatJoin = orderDetailJoin.join("seat", JoinType.INNER);
                    Join<Seat, Object> scheduleJoin = seatJoin.join("schedule", JoinType.INNER);
                    predicateList.add(criteriaBuilder.equal(scheduleJoin.get("id"), dto.getSchedule()));
                }
                if (dto.getPeriod() != null) {
                    LocalDateTime from = LocalDateTime.now().minusMonths(dto.getPeriod());
                    predicateList.add(criteriaBuilder.greaterThanOrEqualTo(root.get("created_time"), from));
                }
                Predicate[] predicateArr = new Predicate[predicateList.size()];
                for (int i = 0; i < predicateArr.length; i++) {
                    predicateArr[i] = predicateList.get(i);
                }
                // Predicate에는 검색조건들이 담길 것이고, 이 Predicate list를 한줄의 predicate로 조립.
                Predicate predicate = criteriaBuilder.and(predicateArr);
                return predicate;
            }
        };
        Page<Ordering> orderList = orderRepository.findAll(specification, pageable);
//        Page객체안에 Entity->Dto로 쉽게 변환할수있는 편의제공
        return orderList.map(o -> this.findById(o.getId()));
    }
}
