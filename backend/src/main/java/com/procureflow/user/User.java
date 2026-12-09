package com.procureflow.user;

import com.procureflow.domain.Actor;
import com.procureflow.domain.Role;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String fullName;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;
    private Long departmentId;
    private Long supplierId;
    private boolean active = true;
    @Version
    private long version;

    public Actor toActor() { return new Actor(id, role, departmentId, supplierId); }
}
