package com.homes.engagement.repository;

import com.homes.engagement.dto.EngagementDtos;
import com.homes.property.dto.PropertyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class EngagementRepository {

    private final JdbcTemplate jdbcTemplate;

    // Saved properties
    public void saveProperty(UUID userId, UUID propertyId) {
        jdbcTemplate.update("""
                INSERT INTO saved_properties(user_id, property_id)
                VALUES (?, ?)
                ON CONFLICT (user_id, property_id) DO NOTHING
                """, userId, propertyId);
    }

    public int removeSavedProperty(UUID userId, UUID propertyId) {
        return jdbcTemplate.update(
                "DELETE FROM saved_properties WHERE user_id = ? AND property_id = ?",
                userId, propertyId);
    }

    public List<EngagementDtos.SavedPropertyResponse> findSavedProperties(
            UUID userId, int limit, long offset) {
        String sql = """
                SELECT p.*, s.saved_at
                FROM saved_properties s
                JOIN properties p ON p.id = s.property_id
                WHERE s.user_id = ? AND p.status = 'PUBLISHED'
                ORDER BY s.saved_at DESC
                LIMIT ? OFFSET ?
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new EngagementDtos.SavedPropertyResponse(mapPropertyResponse(rs),
                        rs.getObject("saved_at", OffsetDateTime.class)),
                userId, limit, offset);
    }

    // Property enquiries
    public UUID createEnquiry(UUID propertyId, UUID senderId, UUID ownerId, String message) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO property_enquiries(property_id, sender_id, owner_id, message)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """, UUID.class, propertyId, senderId, ownerId, message);
    }

    public Optional<EngagementDtos.EnquiryResponse> findEnquiry(UUID id) {
        return jdbcTemplate.query("""
                SELECT e.*, concat_ws(' ', s.first_name, s.last_name) AS sender_name,
                       s.phone_number AS sender_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = s.id), 'MEMBER') AS sender_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_enquiries e
                JOIN app_users s ON s.id = e.sender_id
                JOIN app_users o ON o.id = e.owner_id
                WHERE e.id = ?
                """, this::mapEnquiry, id).stream().findFirst();
    }

    public List<EngagementDtos.EnquiryResponse> findSentEnquiries(UUID userId, int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT e.*, concat_ws(' ', s.first_name, s.last_name) AS sender_name,
                       s.phone_number AS sender_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = s.id), 'MEMBER') AS sender_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_enquiries e
                JOIN app_users s ON s.id = e.sender_id
                JOIN app_users o ON o.id = e.owner_id
                WHERE e.sender_id = ?
                ORDER BY e.created_at DESC LIMIT ? OFFSET ?
                """, this::mapEnquiry, userId, limit, offset);
    }

    public List<EngagementDtos.EnquiryResponse> findReceivedEnquiries(UUID userId, int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT e.*, concat_ws(' ', s.first_name, s.last_name) AS sender_name,
                       s.phone_number AS sender_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = s.id), 'MEMBER') AS sender_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_enquiries e
                JOIN app_users s ON s.id = e.sender_id
                JOIN app_users o ON o.id = e.owner_id
                WHERE e.owner_id = ?
                ORDER BY e.created_at DESC LIMIT ? OFFSET ?
                """, this::mapEnquiry, userId, limit, offset);
    }

    public List<EngagementDtos.EnquiryResponse> findAllEnquiries(int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT e.*, concat_ws(' ', s.first_name, s.last_name) AS sender_name,
                       s.phone_number AS sender_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = s.id), 'MEMBER') AS sender_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_enquiries e
                JOIN app_users s ON s.id = e.sender_id
                JOIN app_users o ON o.id = e.owner_id
                ORDER BY e.created_at DESC LIMIT ? OFFSET ?
                """, this::mapEnquiry, limit, offset);
    }

    public int respondToEnquiry(UUID id, UUID ownerId, String response) {
        return jdbcTemplate.update("""
                UPDATE property_enquiries
                SET status = 'RESPONDED', owner_response = ?,
                    responded_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND owner_id = ? AND status = 'PENDING'
                """, response, id, ownerId);
    }

    public int closeEnquiry(UUID id, UUID senderId) {
        return jdbcTemplate.update("""
                UPDATE property_enquiries
                SET status = 'CLOSED', updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND sender_id = ? AND status IN ('PENDING', 'RESPONDED')
                """, id, senderId);
    }

    // Viewing requests
    public UUID createViewing(UUID propertyId, UUID requesterId, UUID ownerId,
                              OffsetDateTime requestedFor, String message) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO property_viewing_requests
                    (property_id, requester_id, owner_id, requested_for, message)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """, UUID.class, propertyId, requesterId, ownerId, requestedFor, message);
    }

    public Optional<EngagementDtos.ViewingResponse> findViewing(UUID id) {
        return jdbcTemplate.query("""
                SELECT v.*, concat_ws(' ', r.first_name, r.last_name) AS requester_name,
                       r.phone_number AS requester_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = r.id), 'MEMBER') AS requester_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_viewing_requests v
                JOIN app_users r ON r.id = v.requester_id
                JOIN app_users o ON o.id = v.owner_id
                WHERE v.id = ?
                """, this::mapViewing, id).stream().findFirst();
    }

    public List<EngagementDtos.ViewingResponse> findRequestedViewings(UUID userId, int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT v.*, concat_ws(' ', r.first_name, r.last_name) AS requester_name,
                       r.phone_number AS requester_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = r.id), 'MEMBER') AS requester_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_viewing_requests v
                JOIN app_users r ON r.id = v.requester_id
                JOIN app_users o ON o.id = v.owner_id
                WHERE v.requester_id = ?
                ORDER BY v.requested_for DESC LIMIT ? OFFSET ?
                """, this::mapViewing, userId, limit, offset);
    }

    public List<EngagementDtos.ViewingResponse> findOwnerViewings(UUID userId, int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT v.*, concat_ws(' ', r.first_name, r.last_name) AS requester_name,
                       r.phone_number AS requester_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = r.id), 'MEMBER') AS requester_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_viewing_requests v
                JOIN app_users r ON r.id = v.requester_id
                JOIN app_users o ON o.id = v.owner_id
                WHERE v.owner_id = ?
                ORDER BY v.requested_for DESC LIMIT ? OFFSET ?
                """, this::mapViewing, userId, limit, offset);
    }

    public List<EngagementDtos.ViewingResponse> findAllViewings(int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT v.*, concat_ws(' ', r.first_name, r.last_name) AS requester_name,
                       r.phone_number AS requester_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = r.id), 'MEMBER') AS requester_roles,
                       concat_ws(' ', o.first_name, o.last_name) AS owner_name,
                       o.phone_number AS owner_phone,
                       COALESCE((SELECT string_agg(role, ', ' ORDER BY role) FROM user_roles WHERE user_id = o.id), 'MEMBER') AS owner_roles
                FROM property_viewing_requests v
                JOIN app_users r ON r.id = v.requester_id
                JOIN app_users o ON o.id = v.owner_id
                ORDER BY v.requested_for DESC LIMIT ? OFFSET ?
                """, this::mapViewing, limit, offset);
    }

    public int decideViewing(UUID id, UUID ownerId, String status, String response) {
        return jdbcTemplate.update("""
                UPDATE property_viewing_requests
                SET status = ?, owner_response = ?, responded_at = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND owner_id = ? AND status = 'PENDING'
                """, status, response, id, ownerId);
    }

    public int completeViewing(UUID id, UUID ownerId) {
        return jdbcTemplate.update("""
                UPDATE property_viewing_requests
                SET status = 'COMPLETED', updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND owner_id = ? AND status = 'ACCEPTED'
                """, id, ownerId);
    }

    public int cancelViewing(UUID id, UUID requesterId) {
        return jdbcTemplate.update("""
                UPDATE property_viewing_requests
                SET status = 'CANCELLED', updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND requester_id = ? AND status IN ('PENDING', 'ACCEPTED')
                """, id, requesterId);
    }

    // Listing reports
    public UUID createReport(UUID propertyId, UUID reporterId,
                             String category, String details) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO property_reports(property_id, reporter_id, category, details)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """, UUID.class, propertyId, reporterId, category, details);
    }

    public Optional<EngagementDtos.ReportResponse> findReport(UUID id) {
        return jdbcTemplate.query("SELECT * FROM property_reports WHERE id = ?",
                this::mapReport, id).stream().findFirst();
    }

    public List<EngagementDtos.ReportResponse> findUserReports(UUID userId, int limit, long offset) {
        return jdbcTemplate.query("""
                SELECT * FROM property_reports WHERE reporter_id = ?
                ORDER BY created_at DESC LIMIT ? OFFSET ?
                """, this::mapReport, userId, limit, offset);
    }

    public List<EngagementDtos.ReportResponse> findAllReports(String status, int limit, long offset) {
        if (status == null) {
            return jdbcTemplate.query("""
                    SELECT * FROM property_reports ORDER BY created_at DESC LIMIT ? OFFSET ?
                    """, this::mapReport, limit, offset);
        }
        return jdbcTemplate.query("""
                SELECT * FROM property_reports WHERE status = ?
                ORDER BY created_at DESC LIMIT ? OFFSET ?
                """, this::mapReport, status, limit, offset);
    }

    public int reviewReport(UUID id, UUID adminId, String status, String note) {
        return jdbcTemplate.update("""
                UPDATE property_reports
                SET status = ?, reviewed_by = ?, resolution_note = ?,
                    reviewed_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status IN ('OPEN', 'UNDER_REVIEW')
                """, status, adminId, note, id);
    }

    public long countOpenReports() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM property_reports WHERE status IN ('OPEN', 'UNDER_REVIEW')",
                Long.class);
        return count == null ? 0 : count;
    }

    public long countPendingEnquiries() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM property_enquiries WHERE status = 'PENDING'", Long.class);
        return count == null ? 0 : count;
    }

    public long countPendingViewings() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM property_viewing_requests WHERE status = 'PENDING'", Long.class);
        return count == null ? 0 : count;
    }

    private EngagementDtos.EnquiryResponse mapEnquiry(ResultSet rs, int rowNum) throws SQLException {
        return new EngagementDtos.EnquiryResponse(
                rs.getObject("id", UUID.class), rs.getObject("property_id", UUID.class),
                rs.getObject("sender_id", UUID.class), rs.getObject("owner_id", UUID.class),
                rs.getString("message"), rs.getString("status"), rs.getString("owner_response"),
                rs.getObject("responded_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class),
                rs.getString("sender_name"), rs.getString("sender_phone"), rs.getString("sender_roles"),
                rs.getString("owner_name"), rs.getString("owner_phone"), rs.getString("owner_roles"));
    }

    private EngagementDtos.ViewingResponse mapViewing(ResultSet rs, int rowNum) throws SQLException {
        return new EngagementDtos.ViewingResponse(
                rs.getObject("id", UUID.class), rs.getObject("property_id", UUID.class),
                rs.getObject("requester_id", UUID.class), rs.getObject("owner_id", UUID.class),
                rs.getObject("requested_for", OffsetDateTime.class), rs.getString("message"),
                rs.getString("status"), rs.getString("owner_response"),
                rs.getObject("responded_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class),
                rs.getString("requester_name"), rs.getString("requester_phone"), rs.getString("requester_roles"),
                rs.getString("owner_name"), rs.getString("owner_phone"), rs.getString("owner_roles"));
    }

    private EngagementDtos.ReportResponse mapReport(ResultSet rs, int rowNum) throws SQLException {
        return new EngagementDtos.ReportResponse(
                rs.getObject("id", UUID.class), rs.getObject("property_id", UUID.class),
                rs.getObject("reporter_id", UUID.class),
                EngagementDtos.ReportCategory.valueOf(rs.getString("category")),
                rs.getString("details"), EngagementDtos.ReportStatus.valueOf(rs.getString("status")),
                rs.getObject("reviewed_by", UUID.class), rs.getString("resolution_note"),
                rs.getObject("reviewed_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class));
    }

    private PropertyResponse mapPropertyResponse(ResultSet rs) throws SQLException {
        return PropertyResponse.builder()
                .id(rs.getObject("id", UUID.class))
                .title(rs.getString("title"))
                .description(rs.getString("description"))
                .listingType(com.homes.property.model.ListingType.valueOf(rs.getString("listing_type")))
                .propertyType(com.homes.property.model.PropertyType.valueOf(rs.getString("property_type")))
                .price(rs.getBigDecimal("price"))
                .currency(rs.getString("currency"))
                .bedrooms(rs.getObject("bedrooms", Integer.class))
                .bathrooms(rs.getBigDecimal("bathrooms"))
                .county(rs.getString("county"))
                .town(rs.getString("town"))
                .neighbourhood(rs.getString("neighbourhood"))
                .streetAddress(rs.getString("street_address"))
                .status(com.homes.property.model.PropertyStatus.valueOf(rs.getString("status")))
                .createdAt(rs.getObject("created_at", OffsetDateTime.class))
                .updatedAt(rs.getObject("updated_at", OffsetDateTime.class))
                .build();
    }
}
