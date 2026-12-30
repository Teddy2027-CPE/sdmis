package fr.cpe.sdmis.backend.intervention;

import static org.assertj.core.api.Assertions.assertThat;

import fr.cpe.sdmis.backend.IntegrationTest;
import fr.cpe.sdmis.backend.intervention.model.ProposalAlreadyHandledException;
import fr.cpe.sdmis.backend.intervention.model.VehiclesUnavailableException;
import fr.cpe.sdmis.backend.intervention.usecase.ValidateProposalUseCase;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class ConcurrentValidationTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Autowired
    private ValidateProposalUseCase validateProposalUseCase;

    private DispatchScenario scenario;
    private long fireEngineId;
    private long ladderId;

    @BeforeEach
    void createVehicles() {
        scenario = new DispatchScenario(jdbcClient);
        scenario.createStationAndOperator();
        fireEngineId = scenario.createVehicle(11, "FPT");
        ladderId = scenario.createVehicle(12, "EPA");
    }

    @AfterEach
    void deleteCommittedRows() {
        scenario.deleteEverything();
    }

    @RepeatedTest(5)
    void onlyOneOfTwoOperatorsValidatesTheSameProposal() throws Exception {
        long incidentId = scenario.createHouseFire("AWAITING_VALIDATION");
        long proposalId = scenario.createProposal(incidentId, fireEngineId, ladderId);

        List<Throwable> failures = validateTogether(proposalId, proposalId);

        assertThat(failures).singleElement().isInstanceOf(ProposalAlreadyHandledException.class);
        assertThat(scenario.journal(incidentId)).containsExactly("INTERVENTION_VALIDATED");
        assertThat(scenario.assignments(proposalId)).containsExactly("11 DISPATCHED", "12 DISPATCHED");
    }

    @RepeatedTest(5)
    void aVehicleProposedTwiceIsOnlySentOnce() throws Exception {
        long firstProposalId =
                scenario.createProposal(scenario.createHouseFire("AWAITING_VALIDATION"), fireEngineId, ladderId);
        long secondProposalId =
                scenario.createProposal(scenario.createHouseFire("AWAITING_VALIDATION"), fireEngineId, ladderId);

        List<Throwable> failures = validateTogether(firstProposalId, secondProposalId);

        assertThat(failures).singleElement().isInstanceOf(VehiclesUnavailableException.class);
        assertThat(List.of(
                        scenario.statusOf("intervention", firstProposalId),
                        scenario.statusOf("intervention", secondProposalId)))
                .containsExactlyInAnyOrder("DISPATCHED", "PROPOSED");
    }

    private List<Throwable> validateTogether(long firstProposalId, long secondProposalId) throws InterruptedException {
        CyclicBarrier start = new CyclicBarrier(2);
        List<Throwable> failures = new ArrayList<>();
        try (var operators = Executors.newFixedThreadPool(2)) {
            List<Callable<Void>> validations =
                    List.of(() -> validateAfter(start, firstProposalId), () -> validateAfter(start, secondProposalId));
            for (Future<Void> validation : operators.invokeAll(validations)) {
                try {
                    validation.get();
                } catch (ExecutionException exception) {
                    failures.add(exception.getCause());
                }
            }
        }
        return failures;
    }

    private Void validateAfter(CyclicBarrier start, long proposalId) throws Exception {
        start.await();
        validateProposalUseCase.execute(
                proposalId, 0, Set.of(fireEngineId, ladderId), DispatchScenario.OPERATOR_SUBJECT);
        return null;
    }
}
