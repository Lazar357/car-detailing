package rs.ac.signidunum.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.signidunum.entity.Customer;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class CustomerResponse {
    private Integer id;
    private String name;
    private String email;
    private String phone;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}
