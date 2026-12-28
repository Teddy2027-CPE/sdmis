package fr.cpe.sdmis.backend.shared.localization;

import java.util.Locale;
import java.util.Map;

public record LocalizedText(Map<String, String> translations) {

    public LocalizedText {
        translations = Map.copyOf(translations);
    }

    public String translatedTo(Locale language) {
        return translations.getOrDefault(
                language.getLanguage(), translations.get(SupportedLanguages.DEFAULT.getLanguage()));
    }
}
