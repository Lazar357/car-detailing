package rs.ac.signidunum.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    @NotBlank(message = "Email je obavezan")
    @Email(message = "Email nije validan")
    @Size(max = 254, message = "Email je predugačak")
    private String email;

    @NotBlank(message = "Lozinka je obavezna")
    @Size(max = 72, message = "Lozinka je predugačka")
    private String password;
}
