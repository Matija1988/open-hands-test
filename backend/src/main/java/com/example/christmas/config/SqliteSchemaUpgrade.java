package com.example.christmas.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * create table if not exists leaves a database created by an earlier version untouched, and SQLite
 * cannot add a column conditionally, so columns added after the first release are applied here.
 */
@Component
public class SqliteSchemaUpgrade implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SqliteSchemaUpgrade.class);

    private final JdbcTemplate jdbc;

    public SqliteSchemaUpgrade(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!hasColumn("card", "template")) {
            jdbc.execute("alter table card add column template varchar(20) not null default 'CLASSIC'");
            log.info("Added card.template to the existing database");
        }
    }

    private boolean hasColumn(String table, String column) {
        Integer matches = jdbc.queryForObject(
                "select count(*) from pragma_table_info(?) where name = ?", Integer.class, table, column);
        return matches != null && matches > 0;
    }
}
