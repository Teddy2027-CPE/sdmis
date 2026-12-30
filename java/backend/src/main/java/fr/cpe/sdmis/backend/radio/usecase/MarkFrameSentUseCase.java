package fr.cpe.sdmis.backend.radio.usecase;

import fr.cpe.sdmis.backend.radio.repository.SentFrameRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MarkFrameSentUseCase {

    private final SentFrameRepository sentFrameRepository;
    private final Clock clock;

    MarkFrameSentUseCase(SentFrameRepository sentFrameRepository, Clock clock) {
        this.sentFrameRepository = sentFrameRepository;
        this.clock = clock;
    }

    @Transactional
    public void execute(long frameId) {
        sentFrameRepository.markSent(frameId, clock.instant());
    }
}
