package com.homes.property.repository;

import com.homes.property.model.Property;
import com.homes.property.dto.PropertySearchRequest;
import java.util.UUID;
import com.homes.property.model.ListingType;
import com.homes.property.model.PropertyStatus;
import com.homes.property.model.PropertyType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Map;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.List;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;

@Repository
@RequiredArgsConstructor
public class PropertyRepository {

    private final JdbcTemplate jdbcTemplate;

    public UUID save(Property property) {

        String sql = """
            INSERT INTO properties (
                created_by,
                title,
                description,
                listing_type,
                property_type,
                price,
                bedrooms,
                bathrooms,
                county,
                town,
                neighbourhood,
                street_address,
                latitude,
                longitude
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

        return jdbcTemplate.queryForObject(
                sql,
                UUID.class,
                property.getCreatedBy(),
                property.getTitle(),
                property.getDescription(),
                property.getListingType().name(),
                property.getPropertyType().name(),
                property.getPrice(),
                property.getBedrooms(),
                property.getBathrooms(),
                property.getCounty(),
                property.getTown(),
                property.getNeighbourhood(),
                property.getStreetAddress(),
                property.getLatitude(),
                property.getLongitude()
        );
    }

    public Optional<Property> findById(UUID propertyId) {

        String sql = """
            SELECT *
            FROM properties
            WHERE id = ?
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs),
                propertyId
        ).stream().findFirst();
    }
    private Property mapProperty(ResultSet rs) throws SQLException {

        Property property = new Property();

        property.setId(rs.getObject("id", UUID.class));
        property.setCreatedBy(rs.getObject("created_by", UUID.class));
        property.setTitle(rs.getString("title"));
        property.setDescription(rs.getString("description"));

        property.setListingType(
                ListingType.valueOf(rs.getString("listing_type"))
        );

        property.setPropertyType(
                PropertyType.valueOf(rs.getString("property_type"))
        );

        property.setPrice(rs.getBigDecimal("price"));
        property.setCurrency(rs.getString("currency"));
        property.setBedrooms(rs.getObject("bedrooms", Integer.class));
        property.setBathrooms(rs.getBigDecimal("bathrooms"));

        property.setCounty(rs.getString("county"));
        property.setTown(rs.getString("town"));
        property.setNeighbourhood(rs.getString("neighbourhood"));
        property.setStreetAddress(rs.getString("street_address"));
        property.setLatitude(rs.getBigDecimal("latitude"));
        property.setLongitude(rs.getBigDecimal("longitude"));
        property.setStatus(
                PropertyStatus.valueOf(rs.getString("status"))
        );

        property.setCreatedAt(
                rs.getObject("created_at", OffsetDateTime.class)
        );

        property.setUpdatedAt(
                rs.getObject("updated_at", OffsetDateTime.class)
        );

        return property;
    }

    public List<Property> findByOwnerId(UUID ownerId) {

        String sql = """
            SELECT *
            FROM properties
            WHERE created_by = ?
            ORDER BY created_at DESC
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs),
                ownerId
        );
    }
    public List<Property> findPublishedProperties() {

        String sql = """
            SELECT *
            FROM properties
            WHERE status = 'PUBLISHED'
            ORDER BY created_at DESC
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs)
        );
    }
    public Optional<Property> findByOwnerIdAndId(UUID ownerId, UUID propertyId) {

        String sql = """
            SELECT *
            FROM properties
            WHERE created_by = ?
            AND id = ?
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs),
                ownerId,
                propertyId
        ).stream().findFirst();
    }
    public boolean update(Property property) {

        String sql = """
            UPDATE properties
            SET
                title = ?,
                description = ?,
                listing_type = ?,
                property_type = ?,
                price = ?,
                bedrooms = ?,
                bathrooms = ?,
                county = ?,
                town = ?,
                neighbourhood = ?,
                street_address = ?,
                latitude = ?,
                longitude = ?,
                updated_at = CURRENT_TIMESTAMP
               WHERE id = ?
                   AND created_by = ?
                   AND status IN ('DRAFT', 'PUBLISHED')
            """;

        int rowsUpdated = jdbcTemplate.update(
                sql,
                property.getTitle(),
                property.getDescription(),
                property.getListingType().name(),
                property.getPropertyType().name(),
                property.getPrice(),
                property.getBedrooms(),
                property.getBathrooms(),
                property.getCounty(),
                property.getTown(),
                property.getNeighbourhood(),
                property.getStreetAddress(),
                property.getLatitude(),
                property.getLongitude(),
                property.getId(),
                property.getCreatedBy()

        );

        return rowsUpdated == 1;
    }
    public boolean archive(UUID ownerId, UUID propertyId) {

        String sql = """
            UPDATE properties
            SET
                status = 'ARCHIVED',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            AND created_by = ?
            AND status != 'ARCHIVED'
            """;

        int rowsUpdated = jdbcTemplate.update(
                sql,
                propertyId,
                ownerId
        );

        return rowsUpdated == 1;
    }

    public boolean restoreArchived(UUID ownerId, UUID propertyId) {

        String sql = """
        UPDATE properties
        SET
            status = 'DRAFT',
            updated_at = CURRENT_TIMESTAMP
        WHERE id = ?
        AND created_by = ?
        AND status = 'ARCHIVED'
        """;

        int rowsUpdated = jdbcTemplate.update(
                sql,
                propertyId,
                ownerId
        );

        return rowsUpdated == 1;
    }

    public boolean publish(UUID ownerId, UUID propertyId) {

        String sql = """
            UPDATE properties
            SET
                status = 'PUBLISHED',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            AND created_by = ?
            AND status = 'DRAFT'
            """;

        int rowsUpdated = jdbcTemplate.update(
                sql,
                propertyId,
                ownerId
        );

        return rowsUpdated == 1;
    }
    public boolean markAsCompleted(
            UUID ownerId,
            UUID propertyId,
            PropertyStatus newStatus
    ) {

        String sql = """
            UPDATE properties
            SET
                status = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            AND created_by = ?
            AND status = 'PUBLISHED'
            """;

        int rowsUpdated = jdbcTemplate.update(
                sql,
                newStatus.name(),
                propertyId,
                ownerId
        );

        return rowsUpdated == 1;
    }

    public List<Property> searchPublishedProperties(PropertySearchRequest request) {

        SearchConditions conditions = buildSearchConditions(request);

        Map<String, String> allowedSortColumns = Map.of(
                "createdAt", "created_at",
                "price", "price",
                "bedrooms", "bedrooms",
                "title", "title"
        );

        String requestedSortBy = request.getSortBy();

        if (requestedSortBy == null || requestedSortBy.isBlank()) {
            throw new IllegalArgumentException("Sort field is required");
        }

        String sortColumn = allowedSortColumns.get(requestedSortBy.trim());

        if (sortColumn == null) {
            throw new IllegalArgumentException("Invalid sorting field");
        }
        String requestedDirection = request.getSortDirection();

        if (requestedDirection == null || requestedDirection.isBlank()) {
            throw new IllegalArgumentException("Sort direction is required");
        }

        String sortDirection = requestedDirection
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!sortDirection.equals("ASC") && !sortDirection.equals("DESC")) {
            throw new IllegalArgumentException("Invalid sort direction");
        }

        long offset = Math.multiplyExact(
                (long) request.getPage(),
                request.getSize()
        );

        String sql = """
        SELECT *
        FROM properties
        """ + conditions.whereClause() + "\n" + """
        ORDER BY %s %s
        LIMIT ? OFFSET ?
        """.formatted(sortColumn, sortDirection);

        List<Object> parameters = new ArrayList<>(conditions.parameters());

        parameters.add(request.getSize());
        parameters.add(offset);

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs),
                parameters.toArray()
        );
    }
    public List<Property> findAllForAdmin(int limit, long offset) {

        String sql = """
        SELECT *
        FROM properties
        ORDER BY created_at DESC, id DESC
        LIMIT ? OFFSET ?
        """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs),
                limit,
                offset
        );
    }
    public long countAllForAdmin() {

        String sql = "SELECT COUNT(*) FROM properties";

        Long count = jdbcTemplate.queryForObject(sql, Long.class);

        return count != null ? count : 0L;
    }

    public long countPublishedProperties(PropertySearchRequest request) {

        SearchConditions conditions = buildSearchConditions(request);

        String sql = """
            SELECT COUNT(*)
            FROM properties
            """ + conditions.whereClause();

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                conditions.parameters().toArray()
        );

        return count != null ? count : 0L;
    }

    private SearchConditions buildSearchConditions(PropertySearchRequest request) {

        StringBuilder whereClause = new StringBuilder(
                "WHERE status = 'PUBLISHED'"
        );

        List<Object> parameters = new ArrayList<>();
        if (request.getLocation() != null
                && !request.getLocation().isBlank()) {

            whereClause.append(
                    " AND (county ILIKE ? OR town ILIKE ? OR neighbourhood ILIKE ?)"
            );

            String location = "%" + request.getLocation().trim() + "%";

            parameters.add(location);
            parameters.add(location);
            parameters.add(location);
        }

        if (request.getCounty() != null && !request.getCounty().isBlank()) {
            whereClause.append(" AND county ILIKE ?");
            parameters.add("%" + request.getCounty().trim() + "%");
        }

        if (request.getTown() != null && !request.getTown().isBlank()) {
            whereClause.append(" AND town ILIKE ?");
            parameters.add("%" + request.getTown().trim() + "%");
        }

        if (request.getNeighbourhood() != null
                && !request.getNeighbourhood().isBlank()) {
            whereClause.append(" AND neighbourhood ILIKE ?");
            parameters.add("%" + request.getNeighbourhood().trim() + "%");
        }

        if (request.getListingType() != null) {
            whereClause.append(" AND listing_type = ?");
            parameters.add(request.getListingType().name());
        }

        if (request.getPropertyType() != null) {
            whereClause.append(" AND property_type = ?");
            parameters.add(request.getPropertyType().name());
        }

        if (request.getMinPrice() != null) {
            whereClause.append(" AND price >= ?");
            parameters.add(request.getMinPrice());
        }

        if (request.getMaxPrice() != null) {
            whereClause.append(" AND price <= ?");
            parameters.add(request.getMaxPrice());
        }

        if (request.getBedrooms() != null) {
            whereClause.append(" AND bedrooms >= ?");
            parameters.add(request.getBedrooms());
        }

        return new SearchConditions(whereClause.toString(), parameters);
    }

    private record SearchConditions(
            String whereClause,
            List<Object> parameters
    ) {}
    public Optional<Property> findByIdForAdmin(UUID propertyId) {

        String sql = """
        SELECT *
        FROM properties
        WHERE id = ?
        """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapProperty(rs),
                propertyId
        ).stream().findFirst();
    }
    public boolean suspendForAdmin(UUID propertyId) {

        String sql = """
        UPDATE properties
        SET status = 'SUSPENDED',
            updated_at = CURRENT_TIMESTAMP
        WHERE id = ?
          AND status = 'PUBLISHED'
        """;

        int rowsUpdated = jdbcTemplate.update(sql, propertyId);

        return rowsUpdated == 1;
    }
    public boolean restoreSuspendedForAdmin(UUID propertyId) {

        String sql = """
        UPDATE properties
        SET status = 'PUBLISHED',
            updated_at = CURRENT_TIMESTAMP
        WHERE id = ?
          AND status = 'SUSPENDED'
        """;

        int rowsUpdated = jdbcTemplate.update(sql, propertyId);

        return rowsUpdated == 1;
    }
    public long countPropertiesByStatus(PropertyStatus status) {

        String sql = """
        SELECT COUNT(*)
        FROM properties
        WHERE status = ?
        """;

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                status.name()
        );

        return count != null ? count : 0L;
    }

}
