package com.beyond.ticketing.payment.controller;

import com.beyond.ticketing.member.dtos.Inicis.InicisResDto;
import com.beyond.ticketing.member.dtos.Inicis.ProfileDto;
import com.beyond.ticketing.member.dtos.Payment.PaymentResDto;
import com.beyond.ticketing.payment.dtos.PaymentCreateDto;
import com.beyond.ticketing.payment.dtos.PaymentDetailDto;
import com.beyond.ticketing.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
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
    @PostMapping("/order/create")
    public ResponseEntity<?> create(@RequestBody @Valid PaymentCreateDto dto){
        Long id = paymentService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }
    @GetMapping("/order/{id}")
    public PaymentCreateDto findById(@PathVariable Long id){
        return paymentService.findById(id);
    }
    @PostMapping("/payment")//결제정보를 받아와 정보확인 후 결제완료처리하기
    public void payment(@RequestBody PaymentResDto paymentResDto){
        PaymentDetailDto paymentDetailDto = paymentService.getDetails(paymentResDto.getPaymentId());
        paymentService.verificateAndUpdate(paymentDetailDto, paymentResDto.getPaymentId());
    }
}
