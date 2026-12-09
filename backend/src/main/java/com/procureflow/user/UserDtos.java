package com.procureflow.user;

import com.procureflow.domain.Role;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class UserDtos {
    private UserDtos() {}

    public static final String PASSWORD_RULE = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{10,72}$";
    public static final String PASSWORD_MESSAGE = "10-72 characters with upper case, lower case and a digit";

    public record LoginRequest(@NotBlank @Email String email, @NotBlank @Size(max = 72) String password) {}
    public record AuthResponse(String accessToken, UserView user) {}
    public record UserView(Long id, String email, String fullName, Role role, Long departmentId, Long supplierId, boolean active, long version) {
        static UserView of(User u) {
            return new UserView(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getDepartmentId(), u.getSupplierId(), u.isActive(), u.getVersion());
        }
    }
    public record CreateUser(@NotBlank @Email @Size(max = 160) String email, @NotBlank @Size(max = 120) String fullName,
                             @NotNull @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
                             @NotNull Role role, Long departmentId, Long supplierId) {}
    public record UpdateUser(@NotBlank @Size(max = 120) String fullName, @NotNull Role role, Long departmentId,
                             Long supplierId, boolean active, long version) {}
    public record DepartmentRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String name,
                                    @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal annualBudget, long version) {}
    public record DepartmentView(Long id, String code, String name, BigDecimal annualBudget, long version) {
        static DepartmentView of(Department d) {
            return new DepartmentView(d.getId(), d.getCode(), d.getName(), d.getAnnualBudget(), d.getVersion());
        }
    }
}
