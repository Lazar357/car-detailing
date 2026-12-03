package rs.ac.signidunum.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CustomerRequest {
    @NotBlank(message = "Unesite ime i prezime")
    @Size(min = 2, max = 100, message = "Ime i prezime moraju imati između 2 i 100 karaktera")
    private String name;

    @NotBlank(message = "Unesite broj telefona")
    @Pattern(regexp = "^\\+?[0-9][0-9\\s\\-/]{5,19}$", message = "Broj telefona nije validan")
    private String phone;

    @Email(message = "Email nije validan")
    @Size(max = 254, message = "Email je predugačak")
    private String email;
}
