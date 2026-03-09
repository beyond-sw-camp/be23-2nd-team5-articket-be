package com.beyond.ticketing.payment.controller;
import com.beyond.ticketing.member.dtos.Payment.PaymentResDto;
import com.beyond.ticketing.payment.dtos.*;
import com.beyond.ticketing.payment.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("")
public class PaymentController {
    private final PaymentService paymentService;

    @Autowired
    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/order/create")//결제하기 버튼으로 오더생성
    public ResponseEntity<?> create(@RequestBody OrderCreateDto dto) {
        Long id = paymentService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }

    @GetMapping("/order/{id}")//주문 조회
    public OrderDto findById(@PathVariable Long id) {
        return paymentService.findById(id);
    }

    //주문 전체조회
    @GetMapping("/orders")
    public Page<OrderDto> orders(@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable, @ModelAttribute OrderSearchDto searchDto){
        return paymentService.findAll(pageable, searchDto);
    }

    @PostMapping("/payment")//결제정보를 받아와 정보확인(검증), 결제승인 처리하기, 티켓발행
    public void payment(@RequestBody PaymentResDto paymentResDto) {
        PaymentDetailDto paymentDetailDto = paymentService.getDetails(paymentResDto.getPaymentId());
        paymentService.verificateAndUpdate(paymentDetailDto, paymentResDto.getPaymentId(), paymentResDto.getOrderId());
    }

    //실제 취소를 실행하지 않고, 취소 수수료와 환불 예정 금액만 미리 계산
    @PostMapping("/payment/cancel/preview")
    public CancelPreviewDto cancelPreview(@RequestBody CancelDto dto) {
        return paymentService.previewCancel(dto);
    }

    //취소정보를 받아와 취소승인 처리하기
    @PostMapping("/payment/cancel")
    public void cancel(@RequestBody CancelDto dto) {
        CancelResDto cancelResDto = paymentService.cancel(dto);
        paymentService.verificateCancellationAndUpdate(cancelResDto, dto);
    }
}
