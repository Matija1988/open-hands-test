package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Pins the engine and the pragma the app depends on, both of which live in configuration only. */
@SpringBootTest
class SqliteDatabaseTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void theDatabaseIsSqlite() {
        assertThat(jdbc.queryForObject("select sqlite_version()", String.class)).isNotBlank();
    }

    @Test
    void pooledConnectionsEnforceForeignKeys() {
        assertThat(jdbc.queryForObject("pragma foreign_keys", Integer.class)).isEqualTo(1);
    }

    @Test
    void theSchemaIsCreatedFromTheEntities() {
        assertThat(jdbc.queryForObject(
                "select count(*) from sqlite_master where type = 'table' and name in ('app_user', 'card')",
                Integer.class)).isEqualTo(2);
    }
}
