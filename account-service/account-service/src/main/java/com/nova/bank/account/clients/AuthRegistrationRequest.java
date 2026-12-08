package com.nova.bank.account.clients;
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
    private LocalDate dob;
}
