package fr.cpe.sdmis.backend.incident.repository;

public interface DecisionNotifier {

    void requestProposal(long incidentId);
}
