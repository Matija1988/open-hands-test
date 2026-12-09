package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Pins the engine, the constraints and the pragma, all of which live in configuration only. */
@SpringBootTest
class SqliteDatabaseTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void theDatabaseIsSqlite() {
        assertThat(jdbc.queryForObject("select sqlite_version()", String.class)).isNotBlank();
    }

    @Test
    void theSchemaIsCreatedFromTheScript() {
        assertThat(jdbc.queryForObject(
                "select count(*) from sqlite_master where type = 'table' and name in ('app_user', 'card')",
                Integer.class)).isEqualTo(2);
    }

    @Test
    void foreignKeyPragmaIsOnForPooledConnections() {
        assertThat(jdbc.queryForObject("pragma foreign_keys", Integer.class)).isEqualTo(1);
    }

    /** The pragma is worthless without a declared reference, which is what this asserts. */
    @Test
    void theCardTableReferencesItsSender() {
        assertThat(jdbc.queryForObject(
                "select count(*) from pragma_foreign_key_list('card') where \"table\" = 'app_user'",
                Integer.class)).isPositive();
    }

    @Test
    void aCardCannotReferenceASenderThatDoesNotExist() {
        assertThatThrownBy(() -> jdbc.update("""
                insert into card (access_code_hash, created_at, message, open_count,
                                  recipient_email, recipient_name, share_token, sender_id)
                values ('hash', '2026-01-01 00:00:00', 'message', 0,
                        'rudolph@example.test', 'Rudolph', 'orphan-token', 99999)
                """))
                // xerial reports no SQL state, so Spring cannot map this to DataIntegrityViolation.
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("FOREIGN KEY constraint failed");
    }
}
