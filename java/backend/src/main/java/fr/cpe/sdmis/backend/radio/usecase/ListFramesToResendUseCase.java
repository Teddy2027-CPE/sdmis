package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.model.FrameReady;
import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ListFramesToResendUseCase {

    private final SentFrameRepository sentFrameRepository;

    ListFramesToResendUseCase(SentFrameRepository sentFrameRepository) {
        this.sentFrameRepository = sentFrameRepository;
    }

    @Transactional(readOnly = true)
    public List<FrameReady> execute() {
        return sentFrameRepository.findAllUnanswered();
    }
}
