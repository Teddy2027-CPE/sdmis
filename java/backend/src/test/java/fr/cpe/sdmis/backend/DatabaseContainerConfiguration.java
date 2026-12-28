package fr.cpe.sdmis.backend;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
public class DatabaseContainerConfiguration {

    private static final String DATABASE_IMAGE = "postgis/postgis:17-3.7";
    private static final String ROLES_SCRIPT = "../../infra/postgres/init-roles.sh";
    private static final String TEST_PASSWORD = "test";

    @Bean
    PostgreSQLContainer databaseContainer() {
        return new PostgreSQLContainer(DockerImageName.parse(DATABASE_IMAGE).asCompatibleSubstituteFor("postgres"))
                .withDatabaseName("postgres")
                .withUsername("postgres")
                .withEnv("SDMIS_APP_PASSWORD", TEST_PASSWORD)
                .withEnv("SDMIS_DECISION_PASSWORD", TEST_PASSWORD)
                .withEnv("KEYCLOAK_DB_PASSWORD", TEST_PASSWORD)
                .withCopyFileToContainer(
                        MountableFile.forHostPath(ROLES_SCRIPT, 0755), "/docker-entrypoint-initdb.d/20-roles.sh");
    }

    @Bean
    DynamicPropertyRegistrar databaseProperties(PostgreSQLContainer databaseContainer) {
        return registry -> {
            registry.add(
                    "spring.datasource.url",
                    () -> "jdbc:postgresql://%s:%d/sdmis"
                            .formatted(
                                    databaseContainer.getHost(),
                                    databaseContainer.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)));
            registry.add("spring.datasource.username", () -> "sdmis_app");
            registry.add("spring.datasource.password", () -> TEST_PASSWORD);
        };
    }
}
