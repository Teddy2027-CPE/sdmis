package fr.cpe.sdmis.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
class DatabaseSchemaTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void everyForeignKeyHasAnIndex() {
        List<String> foreignKeysWithoutIndex =
                jdbcClient.sql("""
                        SELECT foreign_key.conname
                          FROM pg_constraint foreign_key
                         WHERE foreign_key.contype = 'f'
                           AND foreign_key.connamespace = 'public'::regnamespace
                           AND NOT EXISTS (
                             SELECT 1 FROM pg_index index_definition
                              WHERE index_definition.indrelid = foreign_key.conrelid
                                AND index_definition.indpred IS NULL
                                AND (index_definition.indkey::smallint[])[0:cardinality(foreign_key.conkey) - 1]
                                    @> foreign_key.conkey)
                        """).query(String.class).list();

        assertThat(foreignKeysWithoutIndex).isEmpty();
    }

    @Test
    void requiredResourcesCoverEverySeverityOfEveryEmergencyType() {
        List<String> incompleteIncidentTypes =
                jdbcClient.sql("""
                        SELECT incident_type.code
                          FROM incident_type
                          LEFT JOIN required_resource ON required_resource.incident_type_id = incident_type.id
                         WHERE NOT incident_type.system_managed
                         GROUP BY incident_type.code
                        HAVING count(DISTINCT required_resource.severity) <> 3
                        """).query(String.class).list();

        assertThat(incompleteIncidentTypes).isEmpty();
        assertThat(jdbcClient
                        .sql("SELECT count(*) FROM required_resource")
                        .query(Integer.class)
                        .single())
                .isEqualTo(23);
    }

    @Test
    void decisionServiceOnlyUpdatesTheIncidentColumnsItOwns() {
        assertThat(decisionServiceCan("UPDATE", "incident", "status")).isTrue();
        assertThat(decisionServiceCan("UPDATE", "incident", "processed_severity"))
                .isTrue();
        assertThat(decisionServiceCan("UPDATE", "incident", "version")).isTrue();
        assertThat(decisionServiceCan("UPDATE", "incident", "severity")).isFalse();
        assertThat(decisionServiceCan("UPDATE", "vehicle", "status")).isFalse();
    }

    @Test
    void decisionServiceCannotDispatchAnIntervention() {
        assertThat(decisionServiceCan("INSERT", "intervention", "missing_resources"))
                .isTrue();
        assertThat(decisionServiceCan("INSERT", "intervention", "validated_by")).isFalse();
        assertThat(decisionServiceCan("INSERT", "vehicle_assignment", "radio_number"))
                .isFalse();
        assertThat(decisionServiceCan("UPDATE", "intervention", "status")).isFalse();
        assertThat(decisionServiceCan("UPDATE", "vehicle_assignment", "status")).isFalse();
    }

    @Test
    void decisionServiceCannotReadPersonalAccounts() {
        assertThat(jdbcClient
                        .sql("SELECT has_table_privilege('sdmis_decision', 'user_account', 'SELECT')")
                        .query(Boolean.class)
                        .single())
                .isFalse();
    }

    @Test
    void decisionServiceCannotWriteTheIncidentJournal() {
        assertThat(jdbcClient
                        .sql("SELECT has_table_privilege('sdmis_decision', 'incident_event', 'INSERT')")
                        .query(Boolean.class)
                        .single())
                .isFalse();
    }

    @Test
    @Transactional
    void databaseRejectsAVehicleTypeWithoutCrew() {
        assertThatThrownBy(() -> jdbcClient
                        .sql("UPDATE vehicle_type SET min_crew = 0 WHERE code = 'FPT'")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_vehicle_type_min_crew");
    }

    @Test
    @Transactional
    void databaseRejectsALabelWithoutEveryTranslation() {
        assertThatThrownBy(() -> jdbcClient
                        .sql("UPDATE vehicle_type SET label = '{\"fr\": \"Fourgon\"}' WHERE code = 'FPT'")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_vehicle_type_label");
    }

    private boolean decisionServiceCan(String privilege, String tableName, String columnName) {
        return jdbcClient
                .sql("SELECT has_column_privilege('sdmis_decision', :tableName, :columnName, :privilege)")
                .param("privilege", privilege)
                .param("tableName", tableName)
                .param("columnName", columnName)
                .query(Boolean.class)
                .single();
    }
}
