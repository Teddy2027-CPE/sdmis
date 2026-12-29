package fr.cpe.sdmis.backend.intervention.repository;

import fr.cpe.sdmis.backend.intervention.model.ProposedIntervention;
import java.util.List;

public interface InterventionRepository {

    List<ProposedIntervention> findAllProposed();

    List<ProposedIntervention> findProposedWithoutAnnouncement();
}
