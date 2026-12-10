package com.example.christmas.config;

import java.util.Map;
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

    /** Columns added after the first release, with the definition used on an existing table. */
    private static final Map<String, String> ADDED_COLUMNS = Map.of(
            "template", "alter table card add column template varchar(20) not null default 'CLASSIC'",
            "language", "alter table card add column language varchar(5) not null default 'EN'",
            "font", "alter table card add column font varchar(20) not null default 'ELEGANT'");

    @Override
    public void run(ApplicationArguments args) {
        ADDED_COLUMNS.forEach((column, ddl) -> {
            if (!hasColumn("card", column)) {
                jdbc.execute(ddl);
                log.info("Added card.{} to the existing database", column);
            }
        });
    }

    private boolean hasColumn(String table, String column) {
        Integer matches = jdbc.queryForObject(
                "select count(*) from pragma_table_info(?) where name = ?", Integer.class, table, column);
        return matches != null && matches > 0;
    }
}
