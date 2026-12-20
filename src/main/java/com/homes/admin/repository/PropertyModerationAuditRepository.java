package com.homes.admin.repository;

import com.homes.admin.model.PropertyModerationAction;
import com.homes.admin.dto.PropertyModerationAuditResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PropertyModerationAuditRepository {

    private final JdbcTemplate jdbcTemplate;

    public void save(
            UUID propertyId,
            UUID adminId,
            PropertyModerationAction action,
            String reason
    ) {
        String sql = """
            INSERT INTO property_moderation_audit (
                property_id,
                admin_id,
                action,
                reason
            )
            VALUES (?, ?, ?, ?)
            """;

        jdbcTemplate.update(
                sql,
                propertyId,
                adminId,
                action.name(),
                reason
        );
    }
    public List<PropertyModerationAuditResponse> findByPropertyId(UUID propertyId) {

        String sql = """
        SELECT
            id,
            property_id,
            admin_id,
            action,
            reason,
            created_at
        FROM property_moderation_audit
        WHERE property_id = ?
        ORDER BY created_at DESC, id DESC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                        PropertyModerationAuditResponse.builder()
                                .id(rs.getObject("id", UUID.class))
                                .propertyId(rs.getObject("property_id", UUID.class))
                                .adminId(rs.getObject("admin_id", UUID.class))
                                .action(PropertyModerationAction.valueOf(
                                        rs.getString("action")
                                ))
                                .reason(rs.getString("reason"))
                                .createdAt(rs.getObject(
                                        "created_at",
                                        java.time.OffsetDateTime.class
                                ))
                                .build(),
                propertyId
        );
    }
}