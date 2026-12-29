package fr.cpe.sdmis.backend.shared.localization;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class TranslationsTest {

    static List<Locale> supportedLanguages() {
        return SupportedLanguages.ALL;
    }

    @ParameterizedTest
    @MethodSource("supportedLanguages")
    void everyTextExistsInEveryLanguage(Locale language) throws IOException {
        Properties referenceTexts = readTexts(SupportedLanguages.DEFAULT);
        Properties translatedTexts = readTexts(language);

        assertThat(translatedTexts.stringPropertyNames())
                .isNotEmpty()
                .containsExactlyInAnyOrderElementsOf(referenceTexts.stringPropertyNames());
        assertThat(translatedTexts.values())
                .allSatisfy(text -> assertThat((String) text).isNotBlank());
    }

    private static Properties readTexts(Locale language) throws IOException {
        String languageSuffix = language.equals(SupportedLanguages.DEFAULT) ? "" : "_" + language.getLanguage();
        try (Reader textsReader = new InputStreamReader(
                TranslationsTest.class.getResourceAsStream("/messages" + languageSuffix + ".properties"),
                StandardCharsets.UTF_8)) {
            Properties texts = new Properties();
            texts.load(textsReader);
            return texts;
        }
    }
}
