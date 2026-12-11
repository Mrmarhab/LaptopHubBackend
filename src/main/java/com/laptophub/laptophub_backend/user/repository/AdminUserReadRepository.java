package com.laptophub.laptophub_backend.user.repository;


import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.user.dto.response.AdminUserResponse;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Repository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/** Explicit scalar projection: no password hashes and no per-row profile queries. */
@Repository
public class AdminUserReadRepository {
    private static final String SELECT = """
        SELECT a.id, a.email, a.phone_number, a.role, a.enabled,
               a.email_verified_at, a.phone_verified_at, a.created_at, a.updated_at,
               a.last_login_at, p.first_name, p.last_name, p.id AS profile_id
        """;
    private static final String FROM = """
        FROM laptophub.user_accounts a
        LEFT JOIN laptophub.user_profiles p ON p.user_account_id = a.id
        WHERE a.role IN ('CUSTOMER', 'DELIVERY_STAFF')
        """;
    private static final Map<String,String> SORT_COLUMNS = Map.of(
            "id", "a.id", "email", "a.email", "createdAt", "a.created_at",
            "updatedAt", "a.updated_at", "enabled", "a.enabled", "role", "a.role");
    public static final Set<String> SORT_FIELDS = SORT_COLUMNS.keySet();
    private final NamedParameterJdbcTemplate jdbc;
    public AdminUserReadRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Page<AdminUserResponse> search(String search, Role role, Boolean enabled, Pageable pageable) {
        var params = new MapSqlParameterSource();
        var where = new StringBuilder(FROM);
        if (role != null) {
            where.append("\nAND a.role = :role"); params.addValue("role", role.name());
        }
        if (enabled != null) {
            where.append("\nAND a.enabled = :enabled"); params.addValue("enabled", enabled);
        }
        if (search != null && !search.isBlank()) {
            // Literal substring search: %, _ and quotes are not wildcard syntax.
            where.append("\n").append("""
                 AND (strpos(lower(a.email), lower(:q)) > 0
                   OR strpos(lower(coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '')), lower(:q)) > 0)
                 """);
            params.addValue("q", search);
        }
        String order = pageable.getSort().stream().map(o -> {
            String column = SORT_COLUMNS.get(o.getProperty());
            if (column == null) throw new IllegalArgumentException("Unsupported sort field");
            return column + (o.isAscending() ? " ASC" : " DESC");
        }).collect(Collectors.joining(", "));
        if (order.isEmpty()) order = "a.created_at DESC, a.id DESC";
        long total = Objects.requireNonNull(jdbc.queryForObject("SELECT count(*) " + where, params, Long.class));
        params.addValue("limit", pageable.getPageSize()).addValue("offset", pageable.getOffset());
        var rows = jdbc.query(SELECT + where + " ORDER BY " + order + " LIMIT :limit OFFSET :offset", params, ROW);
        return new PageImpl<>(rows, pageable, total);
    }
    public Optional<AdminUserResponse> findManaged(UUID id) {
        return jdbc.query(SELECT + FROM + " AND a.id = :id", new MapSqlParameterSource("id", id), ROW)
                .stream().findFirst();
    }
    private static final RowMapper<AdminUserResponse> ROW = (rs, n) -> new AdminUserResponse(
            rs.getObject("id", UUID.class), rs.getString("email"), rs.getString("phone_number"),
            Role.valueOf(rs.getString("role")), rs.getBoolean("enabled"),
            rs.getTimestamp("email_verified_at") != null, rs.getTimestamp("phone_verified_at") != null,
            rs.getString("first_name"), rs.getString("last_name"), rs.getObject("profile_id") != null,
            instant(rs,"created_at"), instant(rs,"updated_at"), instant(rs,"last_login_at"));
    private static Instant instant(ResultSet rs, String col) throws SQLException {
        var value = rs.getTimestamp(col); return value == null ? null : value.toInstant();
    }
}
