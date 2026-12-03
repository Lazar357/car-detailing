package rs.ac.signidunum.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import rs.ac.signidunum.entity.Booking;
import rs.ac.signidunum.entity.BookingStatus;
import rs.ac.signidunum.entity.ServiceType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@AllArgsConstructor
public class BookingResponse {
    private Integer id;
    private ServiceType service;
    private BookingStatus status;
    private LocalDate date;
    private LocalTime time;
    private String vehicle;
    private CustomerResponse customer;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getService(),
                booking.getStatus(),
                booking.getDate(),
                booking.getTime(),
                booking.getVehicle(),
                CustomerResponse.from(booking.getCustomer()),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }
}
