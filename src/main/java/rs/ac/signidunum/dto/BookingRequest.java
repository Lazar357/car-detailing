package rs.ac.signidunum.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import rs.ac.signidunum.entity.ServiceType;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class BookingRequest {
    @NotNull(message = "Izaberite tip servisa")
    private ServiceType service;

    @NotNull(message = "Izaberite datum rezervacije")
    @FutureOrPresent(message = "Datum rezervacije ne može biti u prošlosti")
    private LocalDate date;

    @NotNull(message = "Izaberite vreme rezervacije")
    private LocalTime time;

    @Valid
    @NotNull(message = "Unesite podatke korisnika")
    private CustomerDTO customer;

    @NotBlank(message = "Unesite vase vozilo")
    @Size(max = 100, message = "Naziv vozila je predugačak")
    private String vehicle;
}
