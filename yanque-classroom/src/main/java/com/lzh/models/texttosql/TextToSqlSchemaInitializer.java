package com.lzh.models.texttosql;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/** 使用用户提供的 yanque.sql 中八张正式表结构幂等初始化运行与评测存储。 */
@Component
@Order(120)
public class TextToSqlSchemaInitializer implements ApplicationRunner {
    private final DataSource dataSource;

    public TextToSqlSchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
                new ClassPathResource("db/text-to-sql-schema.sql"));
        populator.setContinueOnError(false);
        populator.execute(dataSource);
    }
}
