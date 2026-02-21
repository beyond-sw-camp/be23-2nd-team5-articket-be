package com.beyond.ticketing.payment.dtos;
import com.beyond.ticketing.payment.domain.OrderDetail;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderDto {
    private Long amount;
    private List<Long> orderDetailIds;
    private String uuid;
}
