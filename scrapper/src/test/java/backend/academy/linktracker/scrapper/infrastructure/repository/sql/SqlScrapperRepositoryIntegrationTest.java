package backend.academy.linktracker.scrapper.infrastructure.repository.sql;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.infrastructure.repository.AbstractRepositoryIntegrationTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(
        properties = {
            "app.access-type=SQL",
            "app.scheduler.enabled=false",
            "spring.liquibase.change-log=file:../migrations/master.xml"
        })
@Import(TestcontainersConfiguration.class)
public class SqlScrapperRepositoryIntegrationTest extends AbstractRepositoryIntegrationTest {}
