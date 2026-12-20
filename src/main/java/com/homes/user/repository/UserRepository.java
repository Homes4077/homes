
package com.homes.user.repository;

import com.homes.user.model.User;
import com.homes.user.model.Role;
import com.homes.common.exception.EmailAlreadyExistsException;
import org.springframework.dao.DuplicateKeyException;
import org.postgresql.util.PSQLException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public boolean existsByEmail(String email) {

        String sql = """
            SELECT EXISTS (
                SELECT 1
                FROM app_users
                WHERE email = ?
            )
            """;

        Boolean exists = jdbcTemplate.queryForObject(
                sql,
                Boolean.class,
                email
        );

        return Boolean.TRUE.equals(exists);
    }

    public UUID save(User user) {

        String sql = """
            INSERT INTO app_users (
                first_name,
                last_name,
                email,
                phone_number,
                password_hash
            )
            VALUES (?, ?, ?, ?, ?)
            RETURNING id
            """;

        UUID id;

        try {
            id = jdbcTemplate.queryForObject(
                    sql,
                    UUID.class,
                    user.getFirstName(),
                    user.getLastName(),
                    user.getEmail(),
                    user.getPhoneNumber(),
                    user.getPasswordHash()
            );

        } catch (DuplicateKeyException exception) {

            Throwable cause = exception.getMostSpecificCause();

            if (cause instanceof PSQLException postgresException
                    && postgresException.getServerErrorMessage() != null
                    && "uk_app_users_email".equals(
                    postgresException.getServerErrorMessage()
                            .getConstraint()
            )) {

                throw new EmailAlreadyExistsException(
                        "An account with this email already exists."
                );
            }

            throw exception;
        }

        user.setId(id);

        return id;
    }

    public Optional<User> findByEmail(String email) {

        String sql = """
                SELECT id, first_name, last_name, email,
                       phone_number, password_hash, is_active,
                       created_at, updated_at
                FROM app_users
                WHERE email = ?
                """;

        List<User> users = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    User user = new User();

                    user.setId(rs.getObject("id", UUID.class));
                    user.setFirstName(rs.getString("first_name"));
                    user.setLastName(rs.getString("last_name"));
                    user.setEmail(rs.getString("email"));
                    user.setPhoneNumber(rs.getString("phone_number"));
                    user.setPasswordHash(rs.getString("password_hash"));
                    user.setActive(rs.getBoolean("is_active"));
                    user.setCreatedAt(rs.getObject(
                            "created_at",
                            java.time.OffsetDateTime.class
                    ));
                    user.setUpdatedAt(rs.getObject(
                            "updated_at",
                            java.time.OffsetDateTime.class
                    ));

                    return user;
                },
                email
        );

        return users.stream().findFirst();
    }

    public Optional<User> findById(UUID id) {
        String sql = """
            SELECT id, first_name, last_name, email,
                   phone_number, password_hash, is_active,
                   created_at, updated_at
            FROM app_users
            WHERE id = ?
            """;

        List<User> users = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    User user = new User();
                    user.setId(rs.getObject("id", UUID.class));
                    user.setFirstName(rs.getString("first_name"));
                    user.setLastName(rs.getString("last_name"));
                    user.setEmail(rs.getString("email"));
                    user.setPhoneNumber(rs.getString("phone_number"));
                    user.setPasswordHash(rs.getString("password_hash"));
                    user.setActive(rs.getBoolean("is_active"));
                    user.setCreatedAt(rs.getObject(
                            "created_at",
                            java.time.OffsetDateTime.class
                    ));
                    user.setUpdatedAt(rs.getObject(
                            "updated_at",
                            java.time.OffsetDateTime.class
                    ));
                    return user;
                },
                id
        );

        return users.stream().findFirst();
    }

    public int updateProfile(
            UUID userId,
            String firstName,
            String lastName,
            String phoneNumber
    ) {

        String sql = """
            UPDATE app_users
            SET first_name = ?,
                last_name = ?,
                phone_number = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

        return jdbcTemplate.update(
                sql,
                firstName,
                lastName,
                phoneNumber,
                userId
        );
    }

    public Optional<User> findProfileById(UUID id) {

        String sql = """
                SELECT id, first_name, last_name, email,
                                   phone_number, is_active, created_at, updated_at
                            FROM app_users
                            WHERE id = ?
            """;

        List<User> users = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    User user = new User();


                    user.setId(rs.getObject("id", UUID.class));
                    user.setFirstName(rs.getString("first_name"));
                    user.setLastName(rs.getString("last_name"));
                    user.setEmail(rs.getString("email"));
                    user.setPhoneNumber(rs.getString("phone_number"));
                    user.setActive(rs.getBoolean("is_active"));
                    user.setCreatedAt(rs.getObject(
                            "created_at",
                            java.time.OffsetDateTime.class
                    ));
                    user.setUpdatedAt(rs.getObject(
                            "updated_at",
                            java.time.OffsetDateTime.class
                    ));

                    return user;
                },
                id
        );

        return users.stream().findFirst();
    }

    public List<String> findRolesByUserId(UUID userId) {
        String sql = """
            SELECT role
            FROM user_roles
            WHERE user_id = ?
            ORDER BY role
            """;

        return jdbcTemplate.queryForList(
                sql,
                String.class,
                userId
        );
    }

    public void assignRole(UUID userId, Role role) {
        String sql = """
        INSERT INTO user_roles (user_id, role)
        VALUES (?, ?)
        ON CONFLICT (user_id, role) DO NOTHING
        """;

        jdbcTemplate.update(sql, userId, role.name());
    }

    public List<User> findAllForAdmin() {
        String sql = """
        SELECT id, first_name, last_name, email,
               phone_number, is_active, created_at, updated_at
        FROM app_users
        ORDER BY created_at DESC
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            User user = new User();
            user.setId(rs.getObject("id", UUID.class));
            user.setFirstName(rs.getString("first_name"));
            user.setLastName(rs.getString("last_name"));
            user.setEmail(rs.getString("email"));
            user.setPhoneNumber(rs.getString("phone_number"));
            user.setActive(rs.getBoolean("is_active"));
            user.setCreatedAt(rs.getObject(
                    "created_at",
                    java.time.OffsetDateTime.class
            ));
            user.setUpdatedAt(rs.getObject(
                    "updated_at",
                    java.time.OffsetDateTime.class
            ));
            return user;
        });
    }

    public int revokeRole(UUID userId, Role role) {
        String sql = """
        DELETE FROM user_roles
        WHERE user_id = ? AND role = ?
        """;

        return jdbcTemplate.update(sql, userId, role.name());
    }

    public int updatePasswordHash(UUID userId, String passwordHash) {
        String sql = """
            UPDATE app_users
            SET password_hash = ?, updated_at = CURRENT_TIMESTAMP
            WHERE id = ? AND is_active = TRUE
            """;
        return jdbcTemplate.update(sql, passwordHash, userId);
    }

    public int updateAccountStatus(UUID userId, boolean active) {
        String sql = """
        UPDATE app_users
        SET is_active = ?,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = ?
        """;

        return jdbcTemplate.update(sql, active, userId);
    }
    public List<User> findAllForAdmin(int limit, long offset) {
        String sql = """
        SELECT id, first_name, last_name, email,
               phone_number, is_active, created_at, updated_at
        FROM app_users
        ORDER BY created_at DESC
        LIMIT ? OFFSET ?
        """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            User user = new User();
            user.setId(rs.getObject("id", UUID.class));
            user.setFirstName(rs.getString("first_name"));
            user.setLastName(rs.getString("last_name"));
            user.setEmail(rs.getString("email"));
            user.setPhoneNumber(rs.getString("phone_number"));
            user.setActive(rs.getBoolean("is_active"));
            user.setCreatedAt(rs.getObject(
                    "created_at",
                    java.time.OffsetDateTime.class
            ));
            user.setUpdatedAt(rs.getObject(
                    "updated_at",
                    java.time.OffsetDateTime.class
            ));
            return user;
        }, limit, offset);
    }
    public long countAllForAdmin() {
        String sql = "SELECT COUNT(*) FROM app_users";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return count == null ? 0 : count;
    }
    public long countUsersByStatus(boolean active) {

        String sql = """
        SELECT COUNT(*)
        FROM app_users
        WHERE is_active = ?
        """;

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                active
        );

        return count != null ? count : 0L;
    }


}
