package com.beyond.ticketing.payment.service;
import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.member.dtos.Inicis.ProfileDto;
import com.beyond.ticketing.member.repository.MemberRepository;
import com.beyond.ticketing.payment.domain.Payment;
import com.beyond.ticketing.payment.dtos.PaymentCreateDto;
import com.beyond.ticketing.payment.dtos.PaymentDetailDto;
import com.beyond.ticketing.payment.repository.PaymentRepository;
import com.beyond.ticketing.seat.domain.Seat;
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

@Service
@Transactional
public class PaymentService {
    @Value("${portone.secret}")
    String portoneApiSecret;
    private final PaymentRepository paymentRepository;
    private final MemberRepository memberRepository;
    private final SeatRepository seatRepository;
    @Autowired
    public PaymentService(PaymentRepository paymentRepository, MemberRepository memberRepository, SeatRepository seatRepository) {
        this.paymentRepository = paymentRepository;
        this.memberRepository = memberRepository;
        this.seatRepository = seatRepository;
    }
    public Long create(PaymentCreateDto dto) {
        String email = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        Member member = memberRepository.findByEmail(email).orElseThrow(()->new EntityNotFoundException("사용자가 없습니다."));
        Seat seat = seatRepository.findById(dto.getSeatId()).orElseThrow(()->new EntityNotFoundException("좌석이 없습니다."));
        Payment payment = paymentRepository.save(dto.toEntity(seat, member));
        return payment.getId();
    }

    public PaymentCreateDto findById(Long id) {
        Payment payment = paymentRepository.findById(id).orElseThrow(()->new EntityNotFoundException("엔티티가 없습니다."));
        return PaymentCreateDto.builder()
                .amount(payment.getAmount())
                .seatId(payment.getSeat().getId())
                .build();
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

    public void verificateAndUpdate(PaymentDetailDto paymentDetailDto, String paymentId) {
        if(paymentDetailDto.getStatus().equals("PAID")){

        }
    }
}
