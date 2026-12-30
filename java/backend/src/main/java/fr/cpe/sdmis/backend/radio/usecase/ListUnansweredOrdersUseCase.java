package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.model.UnansweredOrder;
import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListUnansweredOrdersUseCase {

    private final SentFrameRepository sentFrameRepository;

    ListUnansweredOrdersUseCase(SentFrameRepository sentFrameRepository) {
        this.sentFrameRepository = sentFrameRepository;
    }

    @Transactional(readOnly = true)
    public List<UnansweredOrder> execute() {
        return sentFrameRepository.findLastOrdersFailed();
    }
}
