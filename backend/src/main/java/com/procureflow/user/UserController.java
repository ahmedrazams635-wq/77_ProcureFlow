package com.procureflow.user;

import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import com.procureflow.domain.Role;
import com.procureflow.user.UserDtos.*;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    PageResponse<UserView> users(@RequestParam(required = false) String q, @RequestParam(required = false) Role role,
                                 @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
                                 @RequestParam(required = false) String sort) {
        return service.list(q, role, page, size, sort);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    UserView create(@AuthenticationPrincipal Actor actor, @Valid @RequestBody CreateUser body) { return service.create(actor, body); }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    UserView update(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody UpdateUser body) {
        return service.update(actor, id, body);
    }

    @GetMapping("/departments")
    @PreAuthorize("!hasRole('SUPPLIER')")
    List<DepartmentView> departments() { return service.departments(); }

    @PostMapping("/departments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    DepartmentView addDepartment(@AuthenticationPrincipal Actor actor, @Valid @RequestBody DepartmentRequest body) {
        return service.saveDepartment(actor, null, body);
    }

    @PutMapping("/departments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    DepartmentView editDepartment(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody DepartmentRequest body) {
        return service.saveDepartment(actor, id, body);
    }
}
