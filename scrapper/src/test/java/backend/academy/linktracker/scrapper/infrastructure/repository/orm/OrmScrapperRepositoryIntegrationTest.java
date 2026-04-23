package backend.academy.linktracker.scrapper.infrastructure.repository.orm;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.infrastructure.repository.AbstractRepositoryIntegrationTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(
        properties = {
            "app.access-type=ORM",
            "app.scheduler.enabled=false",
            "spring.jpa.hibernate.ddl-auto=none",
            "spring.liquibase.change-log=file:../migrations/master.xml"
        })
@Import(TestcontainersConfiguration.class)
public class OrmScrapperRepositoryIntegrationTest extends AbstractRepositoryIntegrationTest {}
