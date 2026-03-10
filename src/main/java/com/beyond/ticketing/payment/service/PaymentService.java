package com.beyond.ticketing.payment.service;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.*;
import com.beyond.ticketing.payment.dtos.*;
import com.beyond.ticketing.payment.repository.CancellationRepository;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.payment.repository.PaymentRepository;
import com.beyond.ticketing.payment.repository.PaymentTransactionRepository;
import com.beyond.ticketing.payment.repository.TicketRepository;
import com.beyond.ticketing.common.service.SseAlarmService;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatStatus;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.*;
import lombok.extern.slf4j.Slf4j;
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
import java.util.UUID;

@Service
@Transactional
@Slf4j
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
    private final SseAlarmService sseAlarmService;
    private final TicketRepository ticketRepository;

    @Autowired
    public PaymentService(PaymentRepository paymentRepository, MemberRepository memberRepository, OrderRepository orderRepository, SeatRepository seatRepository, RestClient restClient, CancellationRepository cancellationRepository, PaymentTransactionRepository paymentTransactionRepository, StringRedisTemplate stringRedisTemplate, SseAlarmService sseAlarmService, TicketRepository ticketRepository) {
        this.paymentRepository = paymentRepository;
        this.memberRepository = memberRepository;
        this.orderRepository = orderRepository;
        this.seatRepository = seatRepository;
        this.restClient = restClient;
        this.cancellationRepository = cancellationRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sseAlarmService = sseAlarmService;
        this.ticketRepository = ticketRepository;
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

            // 티켓 정보 조회 추가
            Ticket ticket = ticketRepository.findBySeatId(seat.getId()).orElse(null);

            OrderSeatDetailDto dto = OrderSeatDetailDto.builder()
                    .id(seat.getId())
                    .price(seat.getPrice())
                    .seatDefName(seatDefName)
                    .status(seat.getSeatStatus())
                    .version(seat.getVersion())
                    .ticketNumber(ticket != null ? ticket.getTicketNumber() : null)
                    .qrCodeUrl(ticket != null ? ticket.getQrCodeImgUrl() : null)
                    .build();
            dtoList.add(dto);
        }
        Payment payment = paymentRepository.findByOrder(order).orElse(null);
        System.out.println(payment);
        return OrderDto.builder()
                .id(order.getId())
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

        long bookingFeeAmount = order.getOrderList().size() * 2000L;
        long totalPaidAmount = order.getAmount() + bookingFeeAmount;
        if (Long.parseLong(dto.getAmount().getTotal()) != totalPaidAmount) {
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

        // 티켓 생성 로직 추가
        generateTickets(order);

        //결제정보 저장
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("회원이 없습니다"));

        Payment payment = paymentRepository.save(Payment.builder().order(order)
                .paymentId(paymentId).member(member).amount(totalPaidAmount).bookingFeeAmount(bookingFeeAmount).build());

        if (!paymentTransactionRepository.existsByPayment_IdAndTransactionType(
                payment.getId(), PaymentTransactionType.PAYMENT_CONFIRMED
        )) {
            paymentTransactionRepository.save(PaymentTransaction.builder()
                    .payment(payment)
                    .transactionType(PaymentTransactionType.PAYMENT_CONFIRMED)
                    .amount(totalPaidAmount)
                    .pgTransactionId(paymentId)
                    .reason("결제 승인 완료")
                    .build());
        }

        // SSE 알림 발송
        try {
            // 1. 사용자(구매자)에게 알림
            sseAlarmService.sendPaymentNotification(
                    member.getId(),
                    "PAYMENT_SUCCESS",
                    String.format("'%s' 공연 예매가 완료되었습니다. (주문번호: %d)", order.getConcertName(), order.getId()),
                    "/mypage/orders/" + order.getId()
            );

            // 2. 주최자(Organizer)에게 알림
            if (!order.getOrderList().isEmpty()) {
                Member organizer = order.getOrderList().get(0).getSeat().getSchedule().getConcert().getMember();
                String organizerMsg = String.format("새로운 주문이 발생했습니다: '%s' (금액: %,d원)", order.getConcertName(), totalPaidAmount);
                String organizerType = "NEW_ORDER";

                // 고액 결제 알림 (예: 100만원 이상)
                if (totalPaidAmount >= 1000000L) {
                    organizerMsg = "[고액주문] " + organizerMsg;
                    organizerType = "HIGH_VALUE_ORDER";
                }

                sseAlarmService.sendPaymentNotification(
                        organizer.getId(),
                        organizerType,
                        organizerMsg,
                        "/organizer/orders/" + order.getId()
                );
            }
        } catch (Exception e) {
            // 알림 발송 실패가 비즈니스 로직(결제)에 영향을 주지 않도록 예외 처리
            log.error("Failed to send payment success SSE notification", e);
        }
    }

    /**
     * 실제 취소를 실행하지 않고, 취소 수수료와 환불 예정 금액만 미리 계산
     * 프론트에서 “예상 수수료 / 환불 예정 금액”을 보여줄 때 쓰는 메서드
     *
     * 현재 정책:
     * - 예매 수수료(bookingFeeAmount)는 환불 대상에 포함하지 않음
     * - 취소 수수료는 취소 대상 좌석 원금 기준으로 계산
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

        // 취소 수수료는 좌석 원금 기준으로 계산
        long cancellationFee = calculateCancellationFee(originalAmount, daysUntilSchedule);

        // 예매 수수료는 비환불로 보고, 환불 금액은 좌석 원금에서 취소 수수료만 차감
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

    /**
     * 실제 취소 요청을 포트원에 전달하기 전에
     * 취소 요청 접수 이벤트를 원장에 먼저 기록
     * 취소 수수료 계산 결과를 반영해,
     * 실제 환불 예정 금액(refundAmount)만 포트원에 부분 취소 요청
     *
     */
    public CancelResDto cancel(CancelDto dto) {
        // 취소 가능한 상태인지 먼저 검증
        if (isPosssible(dto)) {
            Payment payment = paymentRepository.findByPaymentId(dto.getPaymentId())
                    .orElseThrow(() -> new EntityNotFoundException("주문 내역이 없습니다."));

            // 취소 미리보기 계산 재사용
            CancelPreviewDto previewDto = previewCancel(dto);
            Long refundAmount = previewDto.getRefundAmount();

            // 취소 요청이 들어온 시점을 원장에 기록
            paymentTransactionRepository.save(PaymentTransaction.builder()
                    .payment(payment)
                    .transactionType(PaymentTransactionType.CANCEL_REQUESTED)
                    .amount(0L)
                    .pgTransactionId(null)
                    .reason(dto.getReason())
                    .build());


            // 클라이언트 금액이 아니라 서버 계산 환불 금액으로 취소 요청
            CancelDto cancelRequestDto = CancelDto.builder()
                    .paymentId(dto.getPaymentId())
                    .amount(refundAmount)
                    .seatList(dto.getSeatList())
                    .reason(dto.getReason())
                    .build();

            //주문 취소
            ResponseEntity<CancelResDto> response = restClient.post()
                    .uri("https://api.portone.io/payments/{paymentId}/cancel", dto.getPaymentId())
                    .header("Authorization", "PortOne " + portoneApiSecret)
                    .header("Content-Type", "application/json")
                    .body(cancelRequestDto)
                    .retrieve()
                    .toEntity(CancelResDto.class);
            return response.getBody();

        } else {
            throw new IllegalArgumentException("취소 불가능합니다");
        }
    }

    /**
     * 포트원 취소 성공 이후 좌석/주문 상태를 갱신하고,
     * 환불 완료 금액을 PaymentTransaction 원장에 기록
     */
    public void verificateCancellationAndUpdate(CancelResDto resDto, CancelDto dto) {
        //취소에 대한 검증 후 db에 저장
        if (!"SUCCEEDED".equals(resDto.getCancellation().getStatus())) {
            throw new RuntimeException("취소가 완료되지 않은 상태입니다.");
        }
        Payment payment = paymentRepository.findByPaymentId(dto.getPaymentId()).orElseThrow(() -> new EntityNotFoundException("주문 내역이 없습니다."));
        Ordering order = payment.getOrder();

        // 좌석 상태를 바꾸기 전에 환불 예정 금액을 먼저 계산
        CancelPreviewDto previewDto = previewCancel(dto);
        Long refundAmount = previewDto.getRefundAmount();

        //취소완료 업데이트(취소된 좌석을 다시 AVAILABLE로 변경)
        for (Long seatId : dto.getSeatList()) {
            Seat seat = seatRepository.findById(seatId).orElseThrow(() -> new EntityNotFoundException("결제된 좌석이 존재하지 않습니다."));
            seat.updateStatus(SeatStatus.AVAILABLE);

            // 티켓 상태 변경 (REFUSED로 변경)
            ticketRepository.findBySeatId(seatId).ifPresent(ticket -> {
                ticket.updateStatus(TicketStatus.REFUSED);
            });
        }

        List<OrderDetail> orderList = order.getOrderList();
        boolean hasRemainingSoldSeat = false;

        //아직 SOLD 좌석이 남아 있는지
        for (OrderDetail od : orderList) {
            if (od.getSeat().getSeatStatus().equals(SeatStatus.SOLD)) {
                hasRemainingSoldSeat = true;
                break;
            }
        }

        // 남아 있는 SOLD 좌석이 있으면 부분 환불, 없으면 전체 환불
        PaymentTransactionType refundType;
        if (hasRemainingSoldSeat) {
            // 일부 좌석만 환불된 경우
            order.updateStatus(OrderStatus.REFUNDED);
            refundType = PaymentTransactionType.PARTIAL_REFUNDED;
        } else {
            // 모든 좌석이 환불된 경우
            order.updateStatus(OrderStatus.CANCELED);
            refundType = PaymentTransactionType.REFUND_COMPLETED;
        }

        cancellationRepository.save(Cancellation.builder()
                .payment(payment)
                .amount(refundAmount)
                .pgCancellationId(resDto.getCancellation().getPgCancellationId())
                .build());

        // 실제 환불된 금액만 원장에 음수로 기록
        paymentTransactionRepository.save(PaymentTransaction.builder()
                .payment(payment)
                .transactionType(refundType)
                .amount(-refundAmount)
                .pgTransactionId(resDto.getCancellation().getPgCancellationId())
                .reason(dto.getReason())
                .build());

        // SSE 알림 발송
        try {
            Member member = order.getMember();
            // 1. 사용자(구매자)에게 환불 알림
            sseAlarmService.sendPaymentNotification(
                    member.getId(),
                    "REFUND_SUCCESS",
                    String.format("'%s' 공연 예매 취소 및 환불이 완료되었습니다. (환불금액: %,d원)", order.getConcertName(), refundAmount),
                    "/mypage/orders/" + order.getId()
            );

            // 2. 주최자(Organizer)에게 환불 알림
            if (!order.getOrderList().isEmpty()) {
                Member organizer = order.getOrderList().get(0).getSeat().getSchedule().getConcert().getMember();
                sseAlarmService.sendPaymentNotification(
                        organizer.getId(),
                        "ORDER_REFUNDED",
                        String.format("주문이 취소/환불되었습니다: 주문번호 %d (환불금액: %,d원)", order.getId(), refundAmount),
                        "/organizer/orders/" + order.getId()
                );
            }
        } catch (Exception e) {
            log.error("Failed to send refund success SSE notification", e);
        }
    }

    //취소가능한 상태인지여부확인
    public boolean isPosssible(CancelDto dto) {
        Payment payment = paymentRepository.findByPaymentId(dto.getPaymentId()).orElseThrow(() -> new EntityNotFoundException("주문한 내역이 없습니다."));
        Ordering order = payment.getOrder();

        if (order.getStatus().equals(OrderStatus.CANCELED)) {
            throw new RuntimeException("이미 취소된 주문입니다.");
        }

        List<OrderDetail> orderList = order.getOrderList();
        List<Long> cancelSeatList = dto.getSeatList();

        for (Long seatId : cancelSeatList) {
            boolean isIn = false;
            for (OrderDetail od : orderList) {
                Seat seat = od.getSeat();
                if (seatId.equals(seat.getId()) && seat.getSeatStatus().equals(SeatStatus.SOLD)) {
                    isIn = true;
                    break;
                }
            }
            if (!isIn) {
                throw new RuntimeException("예매한 좌석이 아닙니다.");
            }
        }
        return true;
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
                if (dto.getPeriod() != null && dto.getPeriod() > 0) {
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

    private void generateTickets(Ordering order) {
        for (OrderDetail od : order.getOrderList()) {
            Seat seat = od.getSeat();
            String ticketNumber = "TKT-" + order.getId() + "-" + seat.getId() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            Ticket ticket = Ticket.builder()
                    .ticketNumber(ticketNumber)
                    .qrCodeImgUrl("https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=" + ticketNumber)
                    .barcode(ticketNumber)
                    .status(TicketStatus.ISSUED)
                    .finalPrice(seat.getPrice())
                    .expiresAt(seat.getSchedule().getPlayTime())
                    .seat(seat)
                    .build();

            ticketRepository.save(ticket);
        }
    }
}
