package rs.ac.signidunum.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import rs.ac.signidunum.entity.BookingStatus;

@Getter
@Setter
public class BookingStatusUpdateRequest {
    @NotNull(message = "Izaberite status rezervacije")
    private BookingStatus status;
}
