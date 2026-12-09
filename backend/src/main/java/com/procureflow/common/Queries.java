package com.procureflow.common;

import jakarta.persistence.criteria.Predicate;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public final class Queries {
    private Queries() {}

    /** Page request with a capped size and an allow-list of sortable properties. Format: "field,asc|desc". */
    public static Pageable page(int page, int size, String sort, Set<String> sortable) {
        Sort order = Sort.by(Sort.Direction.DESC, "id");
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            if (!sortable.contains(parts[0])) throw ApiException.badRequest("Cannot sort by " + parts[0]);
            order = Sort.by(parts.length > 1 && parts[1].equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC, parts[0]);
        }
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), order);
    }

    public static <T> Specification<T> all() { return (r, q, cb) -> cb.conjunction(); }

    public static <T> Specification<T> none() { return (r, q, cb) -> cb.disjunction(); }

    public static <T> Specification<T> eq(String field, Object value) {
        return value == null ? all() : (r, q, cb) -> cb.equal(r.get(field), value);
    }

    public static <T> Specification<T> search(String term, String... fields) {
        if (term == null || term.isBlank()) return all();
        String like = "%" + term.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (r, q, cb) -> cb.or(Arrays.stream(fields)
                .map(f -> cb.like(cb.lower(r.<String>get(f)), like, '\\')).toArray(Predicate[]::new));
    }
}
