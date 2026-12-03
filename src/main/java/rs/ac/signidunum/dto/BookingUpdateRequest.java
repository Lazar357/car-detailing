package rs.ac.signidunum.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import rs.ac.signidunum.entity.ServiceType;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class BookingUpdateRequest {
    @NotNull(message = "Izaberite tip servisa")
    private ServiceType service;

    @NotNull(message = "Izaberite datum rezervacije")
    private LocalDate date;

    @NotNull(message = "Izaberite vreme rezervacije")
    private LocalTime time;

    @NotBlank(message = "Unesite vase vozilo")
    @Size(max = 100, message = "Naziv vozila je predugačak")
    private String vehicle;

    @Valid
    private CustomerDTO customer;
}
