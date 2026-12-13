package com.uni.course.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CurriculumCategoryMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public CurriculumCategoryMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // The H2 profile is in-memory and Hibernate creates its schema with the current enum.
        boolean postgres = Boolean.TRUE.equals(jdbc.execute((ConnectionCallback<Boolean>) connection ->
                "PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())));
        if (!postgres) return;

        jdbc.execute("lock table curriculum_items in access exclusive mode");
        boolean legacy = Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (
                    select 1 from pg_constraint
                    where conrelid = 'curriculum_items'::regclass and conname = 'curriculum_items_category_check'
                        and position('COLLEGE' in pg_get_constraintdef(oid)) > 0
                )
                """, Boolean.class));
        if (!legacy) return;
        jdbc.execute("alter table curriculum_items drop constraint curriculum_items_category_check");
        // Older databases can contain the previous pool column. Keep their elective classification.
        jdbc.update("""
                update curriculum_items as item
                set category = case when to_jsonb(item) ->> 'pool_id' is not null then 'ELECTIVE' else 'FACULTY' end
                where category = 'COLLEGE' or (to_jsonb(item) ->> 'pool_id' is not null and category <> 'ELECTIVE')
                """);
        jdbc.execute("alter table curriculum_items add constraint curriculum_items_category_check"
                + " check (category in ('UNIVERSITY', 'FACULTY', 'MAJOR', 'ELECTIVE'))");
    }
}
