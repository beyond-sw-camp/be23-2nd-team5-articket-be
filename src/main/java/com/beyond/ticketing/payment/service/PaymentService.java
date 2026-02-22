package com.beyond.ticketing.payment.service;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.OrderDetail;
import com.beyond.ticketing.payment.domain.OrderStatus;
import com.beyond.ticketing.payment.domain.Ordering;
import com.beyond.ticketing.payment.domain.Payment;
import com.beyond.ticketing.payment.dtos.OrderCreateDto;
import com.beyond.ticketing.payment.dtos.OrderDto;
import com.beyond.ticketing.payment.dtos.PaymentDetailDto;
import com.beyond.ticketing.payment.dtos.OrderSeatDetailDto;
import com.beyond.ticketing.payment.repository.OrderRepository;
import com.beyond.ticketing.payment.repository.PaymentRepository;
import com.beyond.ticketing.seat.domain.Seat;
import com.beyond.ticketing.seat.domain.SeatStatus;
import com.beyond.ticketing.seat.repository.SeatRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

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
    @Autowired
    public PaymentService(PaymentRepository paymentRepository, MemberRepository memberRepository, OrderRepository orderRepository, SeatRepository seatRepository) {
        this.paymentRepository = paymentRepository;
        this.memberRepository = memberRepository;
        this.orderRepository = orderRepository;
        this.seatRepository = seatRepository;
    }

    public Long create(OrderCreateDto dto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()->new EntityNotFoundException("사용자가 없습니다."));
        Ordering ordering =Ordering.builder()
                .member(member)
                .build();
        List<OrderDetail> orderList = ordering.getOrderList();
        Long amount = 0L;
        for(Long seatId : dto.getSeats()){
            Seat seat = seatRepository.findById(seatId).orElseThrow(()->new EntityNotFoundException("좌석이 없습니다"));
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
        Ordering order = orderRepository.findById(id).orElseThrow(()->new EntityNotFoundException("엔티티가 없습니다."));
        Long amount = 0L;
        List<OrderSeatDetailDto> dtoList = new ArrayList<>();
        for(OrderDetail orderDetail : order.getOrderList()){
            amount += orderDetail.getSeat().getPrice();
            Seat seat = orderDetail.getSeat();
            String seatDefName = "" + seat.getSeatDefinition().getSeatSection().getName()
                    +seat.getSeatDefinition().getRowNo()
                    +seat.getSeatDefinition().getSeatNo();
            OrderSeatDetailDto dto = OrderSeatDetailDto.builder()
                    .id(seat.getId())
                    .price(seat.getPrice())
                    .seatDefName(seatDefName)
                    .version(seat.getVersion())
                    .build();
            dtoList.add(dto);
        }
        return OrderDto.builder()
                .scheduleDate(order.getScheduleDate())
                .concertName(order.getConcertName())
                .amount(amount)
                .seatDetails(dtoList)
                .status(order.getStatus())
                .uuid(order.getUuid()).build();
    }

    public PaymentDetailDto getDetails(String paymentId) {
        RestClient restClient = RestClient.create();
        MultiValueMap<String,String> params = new LinkedMultiValueMap<>();
        //서버 투 서버 get요청 보내기
        String url = "https://api.portone.io/payments/" + paymentId;
        ResponseEntity<PaymentDetailDto> response = restClient.get()
                .uri(url)
                .header("Authorization", "PortOne " + portoneApiSecret)
                .retrieve()
                .toEntity(PaymentDetailDto.class);
        return response.getBody();
    }

    public void verificateAndUpdate(PaymentDetailDto dto, String paymentId) {
        if(!"PAID".equals(dto.getStatus())){
            throw new RuntimeException("결제가 완료되지 않은 상태입니다.");
        }
        Ordering order = orderRepository.findByUuid(paymentId).orElseThrow(()->new EntityNotFoundException("주문이 없습니다."));
        if(Long.parseLong(dto.getAmount().getTotal()) != order.getAmount()){
            throw new RuntimeException("금액 변조가능성이 있습니다.");
        }
        //결제완료 업데이트
        order.updateStatus(OrderStatus.PAID);
        List<OrderDetail> list = order.getOrderList();
        for(OrderDetail od : list){
            od.getSeat().updateStatus(SeatStatus.SOLD);
        }
        //결제정보 저장
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()->new EntityNotFoundException("회원이 없습니다"));
        paymentRepository.save(Payment.builder()
                .paymentId(paymentId).member(member).amount(order.getAmount()).build());
    }
}
