package com.school.schoolMngCore.dto;

import com.school.schoolMngCore.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserReqDto {


    private Long schoolId;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;

    @Email(message = "Email should be valid")
    @NotBlank(message = "Email is required")
    private String emailId;

    @Pattern(regexp = "^[0-9]{10}$", message = "Mobile number should be 10 digits")
    @NotBlank(message = "Mobile number is required")
    private String mobileNumber;

   // @NotNull(message = "User role is required")
    private UserRole role;

    /**
     * Optional:
     * If not provided, backend should default it to true
     */
    @Builder.Default
    private boolean enabled = true;

}
