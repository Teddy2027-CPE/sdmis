package fr.cpe.sdmis.backend.shared.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ProblemCodeTest {

    @ParameterizedTest
    @EnumSource
    void everyProblemHasItsTexts(ProblemCode problemCode) {
        ResourceBundle texts = ResourceBundle.getBundle("messages", Locale.ROOT);

        assertThat(texts.keySet()).contains(problemCode.titleKey(), problemCode.detailKey());
    }
}
