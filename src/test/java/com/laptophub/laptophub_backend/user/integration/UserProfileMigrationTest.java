package com.laptophub.laptophub_backend.user.integration;

import org.flywaydb.core.Flyway;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class UserProfileMigrationTest {

    private static final String TEST_DATABASE =
            "laptophub_profile_test";

    private static final String TEST_PASSWORD_HASH =
            new BCryptPasswordEncoder(10)
                    .encode("TestPassword@2026");

    @Container
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(
                    "postgres:17-alpine"
            )
                    .withDatabaseName(TEST_DATABASE)
                    .withUsername("test_user")
                    .withPassword("test_password");

    // ======================================================
    // DATABASE INITIALIZATION
    // ======================================================

    @BeforeAll
    static void migrateDatabase() throws SQLException {

        try (
                Connection connection = connection();
                Statement statement =
                        connection.createStatement()
        ) {

            statement.execute(
                    "CREATE SCHEMA IF NOT EXISTS laptophub"
            );
        }

        Flyway.configure()
                .dataSource(
                        POSTGRES.getJdbcUrl(),
                        POSTGRES.getUsername(),
                        POSTGRES.getPassword()
                )
                .locations("classpath:db/migration")
                .schemas("laptophub")
                .defaultSchema("laptophub")
                .createSchemas(false)
                .validateOnMigrate(true)
                .validateMigrationNaming(true)
                .cleanDisabled(true)
                .target("8")
                .load()
                .migrate();
    }

    // ======================================================
    // TEST 01 — DATABASE ISOLATION
    // ======================================================

    @Test
    void shouldUseIsolatedTestDatabase()
            throws SQLException {

        try (
                Connection connection = connection();
                Statement statement =
                        connection.createStatement();
                ResultSet resultSet = statement.executeQuery(
                        "SELECT current_database()"
                )
        ) {

            assertTrue(resultSet.next());

            assertEquals(
                    TEST_DATABASE,
                    resultSet.getString(1)
            );
        }
    }

    // ======================================================
    // TEST 02 — FLYWAY MIGRATION
    // ======================================================

    @Test
    void shouldApplyMigrationV8()
            throws SQLException {

        String sql = """
                SELECT success
                FROM laptophub.flyway_schema_history
                WHERE version = '8'
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql);
                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            assertTrue(resultSet.next());
            assertTrue(resultSet.getBoolean("success"));
        }
    }

    // ======================================================
    // TEST 03 — TABLE CREATION
    // ======================================================

    @Test
    void shouldCreateUserProfilesTable()
            throws SQLException {

        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.tables
                    WHERE table_schema = 'laptophub'
                    AND table_name = 'user_profiles'
                )
                """;

        try (
                Connection connection = connection();
                Statement statement =
                        connection.createStatement();
                ResultSet resultSet =
                        statement.executeQuery(sql)
        ) {

            assertTrue(resultSet.next());
            assertTrue(resultSet.getBoolean(1));
        }
    }

    // ======================================================
    // TEST 04 — VALID PROFILE INSERTION
    // ======================================================

    @Test
    void shouldInsertValidUserProfile()
            throws SQLException {

        UUID accountId = createUserAccount();
        UUID profileId = UUID.randomUUID();

        insertProfile(
                profileId,
                accountId,
                "Mohamed",
                "Arhab"
        );

        String sql = """
                SELECT user_account_id,
                       first_name,
                       last_name,
                       version
                FROM laptophub.user_profiles
                WHERE id = ?
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(1, profileId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                assertTrue(resultSet.next());

                assertEquals(
                        accountId,
                        resultSet.getObject(
                                "user_account_id",
                                UUID.class
                        )
                );

                assertEquals(
                        "Mohamed",
                        resultSet.getString("first_name")
                );

                assertEquals(
                        "Arhab",
                        resultSet.getString("last_name")
                );

                assertEquals(
                        0L,
                        resultSet.getLong("version")
                );
            }
        }
    }

    // ======================================================
    // TEST 05 — UNIQUE ACCOUNT PROFILE
    // ======================================================

    @Test
    void shouldRejectDuplicateProfileForSameAccount()
            throws SQLException {

        UUID accountId = createUserAccount();

        insertProfile(
                UUID.randomUUID(),
                accountId,
                "Mohamed",
                "Arhab"
        );

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "Second",
                        "Profile"
                )
        );

        assertEquals(
                "23505",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 06 — FOREIGN KEY VALIDATION
    // ======================================================

    @Test
    void shouldRejectProfileForNonExistingAccount() {

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Mohamed",
                        "Arhab"
                )
        );

        assertEquals(
                "23503",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 07 — NULL FIRST NAME
    // ======================================================

    @Test
    void shouldRejectNullFirstName()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        null,
                        "Arhab"
                )
        );

        assertEquals(
                "23502",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 08 — NULL LAST NAME
    // ======================================================

    @Test
    void shouldRejectNullLastName()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "Mohamed",
                        null
                )
        );

        assertEquals(
                "23502",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 09 — BLANK FIRST NAME
    // ======================================================

    @Test
    void shouldRejectBlankFirstName()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "   ",
                        "Arhab"
                )
        );

        assertEquals(
                "23514",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 10 — BLANK LAST NAME
    // ======================================================

    @Test
    void shouldRejectBlankLastName()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "Mohamed",
                        "   "
                )
        );

        assertEquals(
                "23514",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 11 — MINIMUM FIRST NAME LENGTH
    // ======================================================

    @Test
    void shouldRejectFirstNameShorterThanTwoCharacters()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "A",
                        "Arhab"
                )
        );

        assertEquals(
                "23514",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 12 — MINIMUM LAST NAME LENGTH
    // ======================================================

    @Test
    void shouldRejectLastNameShorterThanTwoCharacters()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "Mohamed",
                        "A"
                )
        );

        assertEquals(
                "23514",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 13 — MAXIMUM FIRST NAME LENGTH
    // ======================================================

    @Test
    void shouldRejectFirstNameLongerThan100Characters()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "A".repeat(101),
                        "Arhab"
                )
        );

        assertEquals(
                "22001",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 14 — MAXIMUM LAST NAME LENGTH
    // ======================================================

    @Test
    void shouldRejectLastNameLongerThan100Characters()
            throws SQLException {

        UUID accountId = createUserAccount();

        SQLException exception = assertThrows(
                SQLException.class,
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "Mohamed",
                        "A".repeat(101)
                )
        );

        assertEquals(
                "22001",
                exception.getSQLState()
        );
    }

    // ======================================================
    // TEST 15 — TAMIL NAME SUPPORT
    // ======================================================

    @Test
    void shouldSupportTamilNames()
            throws SQLException {

        UUID accountId = createUserAccount();

        assertDoesNotThrow(
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "முகமது",
                        "அர்ஹப்"
                )
        );
    }

    // ======================================================
    // TEST 16 — SINHALA NAME SUPPORT
    // ======================================================

    @Test
    void shouldSupportSinhalaNames()
            throws SQLException {

        UUID accountId = createUserAccount();

        assertDoesNotThrow(
                () -> insertProfile(
                        UUID.randomUUID(),
                        accountId,
                        "නිමල්",
                        "පෙරේරා"
                )
        );
    }

    // ======================================================
    // TEST 17 — NEGATIVE VERSION PREVENTION
    // ======================================================

    @Test
    void shouldRejectNegativeVersion()
            throws SQLException {

        UUID accountId = createUserAccount();

        String sql = """
                INSERT INTO laptophub.user_profiles (
                    id,
                    user_account_id,
                    first_name,
                    last_name,
                    created_at,
                    updated_at,
                    version
                )
                VALUES (?, ?, ?, ?, NOW(), NOW(), -1)
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(
                    1,
                    UUID.randomUUID()
            );

            statement.setObject(2, accountId);
            statement.setString(3, "Mohamed");
            statement.setString(4, "Arhab");

            SQLException exception = assertThrows(
                    SQLException.class,
                    statement::executeUpdate
            );

            assertEquals(
                    "23514",
                    exception.getSQLState()
            );
        }
    }

    // ======================================================
    // TEST 18 — ACCOUNT DELETION RESTRICTION
    // ======================================================

    @Test
    void shouldPreventDeletingAccountWithProfile()
            throws SQLException {

        UUID accountId = createUserAccount();

        insertProfile(
                UUID.randomUUID(),
                accountId,
                "Mohamed",
                "Arhab"
        );

        String sql = """
                DELETE FROM laptophub.user_accounts
                WHERE id = ?
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(1, accountId);

            SQLException exception = assertThrows(
                    SQLException.class,
                    statement::executeUpdate
            );

            assertEquals(
                    "23503",
                    exception.getSQLState()
            );
        }
    }

    // ======================================================
    // TEST 19 — OPTIONAL PROFILE
    // ======================================================

    @Test
    void shouldAllowAccountWithoutProfile()
            throws SQLException {

        UUID accountId = createUserAccount();

        String sql = """
                SELECT COUNT(*)
                FROM laptophub.user_profiles
                WHERE user_account_id = ?
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(1, accountId);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                assertTrue(resultSet.next());

                assertEquals(
                        0L,
                        resultSet.getLong(1)
                );
            }
        }
    }

    // ======================================================
    // TEST 20 — MULTIPLE CUSTOMER PROFILES
    // ======================================================

    @Test
    void shouldCreateProfilesForDifferentAccounts()
            throws SQLException {

        UUID firstAccountId = createUserAccount();
        UUID secondAccountId = createUserAccount();

        assertDoesNotThrow(() -> {

            insertProfile(
                    UUID.randomUUID(),
                    firstAccountId,
                    "First",
                    "Customer"
            );

            insertProfile(
                    UUID.randomUUID(),
                    secondAccountId,
                    "Second",
                    "Customer"
            );
        });
    }

    // ======================================================
    // HELPER 01 — SAFE DATABASE CONNECTION
    // ======================================================

    private static Connection connection()
            throws SQLException {

        Connection connection =
                DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(),
                        POSTGRES.getUsername(),
                        POSTGRES.getPassword()
                );

        try (
                Statement statement =
                        connection.createStatement();
                ResultSet resultSet =
                        statement.executeQuery(
                                "SELECT current_database()"
                        )
        ) {

            if (!resultSet.next()
                    || !TEST_DATABASE.equals(
                    resultSet.getString(1)
            )) {

                throw new IllegalStateException(
                        "Unsafe database connection. "
                                + "Integration tests must use "
                                + TEST_DATABASE
                );
            }

            return connection;

        } catch (SQLException | RuntimeException exception) {

            try {
                connection.close();
            } catch (SQLException closeException) {
                exception.addSuppressed(closeException);
            }

            throw exception;
        }
    }

    // ======================================================
    // HELPER 02 — CREATE TEST USER ACCOUNT
    // ======================================================

    private UUID createUserAccount()
            throws SQLException {

        UUID accountId = UUID.randomUUID();

        String email =
                "profile-" + accountId + "@example.com";

        String sql = """
                INSERT INTO laptophub.user_accounts (
                    id,
                    email,
                    password_hash,
                    role,
                    enabled,
                    credential_version,
                    created_at,
                    updated_at,
                    version
                )
                VALUES (
                    ?, ?, ?, 'CUSTOMER',
                    TRUE, 0, NOW(), NOW(), 0
                )
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(1, accountId);
            statement.setString(2, email);
            statement.setString(3, TEST_PASSWORD_HASH);

            assertEquals(
                    1,
                    statement.executeUpdate()
            );
        }

        return accountId;
    }

    // ======================================================
    // HELPER 03 — INSERT TEST USER PROFILE
    // ======================================================

    private void insertProfile(
            UUID profileId,
            UUID accountId,
            String firstName,
            String lastName
    ) throws SQLException {

        String sql = """
                INSERT INTO laptophub.user_profiles (
                    id,
                    user_account_id,
                    first_name,
                    last_name,
                    created_at,
                    updated_at,
                    version
                )
                VALUES (?, ?, ?, ?, NOW(), NOW(), 0)
                """;

        try (
                Connection connection = connection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setObject(1, profileId);
            statement.setObject(2, accountId);
            statement.setString(3, firstName);
            statement.setString(4, lastName);

            assertEquals(
                    1,
                    statement.executeUpdate()
            );
        }
    }
}