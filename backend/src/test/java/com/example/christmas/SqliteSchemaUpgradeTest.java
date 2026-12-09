package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.config.SqliteSchemaUpgrade;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class SqliteSchemaUpgradeTest {

    @Test
    void addsTheTemplateColumnToADatabaseCreatedBeforeTemplates(@TempDir Path dir) {
        JdbcTemplate jdbc = database(dir);
        jdbc.execute("create table card (id integer primary key, message varchar(2000) not null)");
        jdbc.update("insert into card (message) values ('written before templates existed')");

        upgrade(jdbc);

        assertThat(columns(jdbc)).contains("template", "language");
        assertThat(jdbc.queryForObject("select template from card", String.class)).isEqualTo("CLASSIC");
        assertThat(jdbc.queryForObject("select language from card", String.class)).isEqualTo("EN");
    }

    @Test
    void leavesAnUpToDateDatabaseUntouched(@TempDir Path dir) {
        JdbcTemplate jdbc = database(dir);
        jdbc.execute("""
                create table card (
                    id integer primary key,
                    message varchar(2000) not null,
                    template varchar(20) not null default 'CLASSIC',
                    language varchar(5) not null default 'EN'
                )
                """);
        jdbc.update("insert into card (message, template, language) values ('new', 'FROST', 'DE')");

        upgrade(jdbc);
        upgrade(jdbc);

        assertThat(jdbc.queryForObject("select template from card", String.class)).isEqualTo("FROST");
        assertThat(jdbc.queryForObject("select language from card", String.class)).isEqualTo("DE");
    }

    private static void upgrade(JdbcTemplate jdbc) {
        new SqliteSchemaUpgrade(jdbc).run(new DefaultApplicationArguments());
    }

    private static JdbcTemplate database(Path dir) {
        return new JdbcTemplate(new DriverManagerDataSource("jdbc:sqlite:" + dir.resolve("legacy.db")));
    }

    private static java.util.List<String> columns(JdbcTemplate jdbc) {
        return jdbc.queryForList("select name from pragma_table_info('card')", String.class);
    }
}
