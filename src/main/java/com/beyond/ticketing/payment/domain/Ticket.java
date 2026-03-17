package com.beyond.ticketing.payment.domain;

import com.beyond.ticketing.member.domain.Member;
import com.beyond.ticketing.seat.domain.Seat;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter
@ToString
@Builder
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String ticketNumber;
    private String qrCodeImgUrl;
    private String barcode;
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private TicketStatus status = TicketStatus.ISSUED;
    private Long finalPrice;
    private LocalDateTime usedAt;
    private LocalDateTime expiresAt;
    @ManyToOne
    @JoinColumn(name = "seat_id", foreignKey = @ForeignKey(ConstraintMode.CONSTRAINT))
    private Seat seat;

    public void updateStatus(TicketStatus status) {
        this.status = status;
    }
}
