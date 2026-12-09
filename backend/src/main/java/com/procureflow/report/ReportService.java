package com.procureflow.report;

import com.procureflow.common.ApiException;
import com.procureflow.domain.Actor;
import com.procureflow.domain.Csv;
import com.procureflow.domain.Role;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ReportService {
    private final NamedParameterJdbcTemplate jdbc;

    /** The department scope is part of the cache key, so cached figures never cross departments. */
    @Cacheable(cacheNames = "reports", key = "#type.name() + ':' + #departmentScope + ':' + #from + ':' + #to")
    public List<Map<String, Object>> run(ReportType type, Long departmentScope, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) throw ApiException.badRequest("'to' must not be before 'from'");
        var params = new MapSqlParameterSource()
                .addValue("dept", departmentScope, java.sql.Types.BIGINT)
                .addValue("from", Timestamp.from(from.atStartOfDay().toInstant(ZoneOffset.UTC)))
                .addValue("to", Timestamp.from(to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)));
        return jdbc.queryForList(type.sql, params);
    }

    public Long scopeOf(Actor actor) {
        if (actor.role() != Role.DEPARTMENT_MANAGER) return null;
        if (actor.departmentId() == null) throw ApiException.forbidden("No department assigned");
        return actor.departmentId();
    }

    public String csv(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) return "";
        List<String> header = List.copyOf(rows.get(0).keySet());
        return Csv.write(header, rows.stream().map(r -> (List<Object>) new ArrayList<Object>(new LinkedHashMap<>(r).values())).toList());
    }
}
