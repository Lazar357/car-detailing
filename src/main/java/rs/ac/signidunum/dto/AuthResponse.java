package rs.ac.signidunum.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import rs.ac.signidunum.entity.Role;

@Getter
@Setter
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private Integer id;
    private String name;
    private String email;
    private String phone;
    private Role role;
}
