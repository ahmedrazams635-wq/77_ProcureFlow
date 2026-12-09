package com.procureflow.supplier;

import com.procureflow.user.UserDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class SupplierDtos {
    private SupplierDtos() {}

    public record Profile(@NotBlank @Size(max = 160) String name, @NotBlank @Size(max = 40) String taxId,
                          @NotBlank @Email @Size(max = 160) String email, @Size(max = 40) String phone,
                          @Size(max = 300) String address, @Size(max = 80) String category, long version) {}
    public record Registration(@NotNull @Valid Profile company, @NotBlank @Size(max = 120) String contactName,
                               @NotBlank @Email @Size(max = 160) String loginEmail,
                               @NotNull @Pattern(regexp = UserDtos.PASSWORD_RULE, message = UserDtos.PASSWORD_MESSAGE) String password) {}
    public record ContactRequest(@NotBlank @Size(max = 120) String name, @NotBlank @Email @Size(max = 160) String email,
                                 @Size(max = 40) String phone, @Size(max = 80) String position) {}
    public record StatusChange(@NotNull SupplierStatus status, @Size(max = 500) String comment, long version) {}
    public record Rating(@Min(1) @Max(5) int rating, @NotBlank @Size(max = 500) String comment) {}

    public record Summary(Long id, String name, String taxId, String email, String category, SupplierStatus status, long version) {
        static Summary of(Supplier s) {
            return new Summary(s.getId(), s.getName(), s.getTaxId(), s.getEmail(), s.getCategory(), s.getStatus(), s.getVersion());
        }
    }
    public record Contact(Long id, String name, String email, String phone, String position) {}
    public record Document(Long id, String name, String contentType, long sizeBytes, Instant uploadedAt) {}
    public record History(String type, String status, Integer rating, String comment, Instant at) {}
    public record Detail(Summary summary, String phone, String address, List<Contact> contacts,
                         List<Document> documents, List<History> history) {}
}
