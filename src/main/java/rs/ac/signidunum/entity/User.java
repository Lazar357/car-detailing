package rs.ac.signidunum.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank(message = "Ime i prezime su obavezni")
    @Size(max = 100, message = "Ime i prezime je predugačko")
    @Column(nullable = false, length = 100)
    private String name;

    @Email(message = "Email nije validan")
    @NotBlank(message = "Email je obavezan")
    @Size(max = 254, message = "Email je predugačak")
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @NotBlank(message = "Broj telefona je obavezan")
    @Pattern(regexp = "^\\+?[0-9][0-9\\s\\-/]{5,19}$", message = "Broj telefona nije validan")
    @Column(nullable = false, length = 20)
    private String phone;

    @JsonIgnore
    @NotBlank(message = "Lozinka je obavezna")
    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.USER;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
