package novabank.employee.client;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import lombok.Data;

import java.time.LocalDate;

@Data
public class AuthRegistrationRequest {
    private String name;
    private String email;
    private String phone;
    private String password;
    private String roleName;
    private String branchName;
    private String branchCode;
    private String ifsc;
    @NotNull(message = "Date of Birth is required")
    @Past(message = "Date of Birth must be in the past")
    private LocalDate dob;
}
