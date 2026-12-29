package fr.cpe.sdmis.decision;

import org.flywaydb.core.Flyway;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
class DatabaseContainerConfiguration {

    private static final String DATABASE_IMAGE = "postgis/postgis:17-3.7";
    private static final String ROLES_SCRIPT = "../../infra/postgres/init-roles.sh";
    private static final String BACKEND_SCRIPTS = "filesystem:../backend/src/main/resources/db/";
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
    BackendDatabase backendDatabase(PostgreSQLContainer databaseContainer) {
        DriverManagerDataSource backendDataSource =
                new DriverManagerDataSource(urlOf(databaseContainer), "sdmis_app", TEST_PASSWORD);
        Flyway.configure()
                .dataSource(backendDataSource)
                .locations(BACKEND_SCRIPTS + "migration", BACKEND_SCRIPTS + "demo")
                .load()
                .migrate();
        return new BackendDatabase(JdbcClient.create(backendDataSource));
    }

    @Bean
    JdbcConnectionDetails decisionConnection(PostgreSQLContainer databaseContainer, BackendDatabase migratedDatabase) {
        return new JdbcConnectionDetails() {
            @Override
            public String getUsername() {
                return "sdmis_decision";
            }

            @Override
            public String getPassword() {
                return TEST_PASSWORD;
            }

            @Override
            public String getJdbcUrl() {
                return urlOf(databaseContainer);
            }
        };
    }

    private static String urlOf(PostgreSQLContainer databaseContainer) {
        return "jdbc:postgresql://%s:%d/sdmis"
                .formatted(
                        databaseContainer.getHost(),
                        databaseContainer.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT));
    }

    record BackendDatabase(JdbcClient jdbcClient) {}
}
