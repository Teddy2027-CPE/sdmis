package fr.cpe.sdmis.backend.shared.web;

import fr.cpe.sdmis.backend.shared.localization.LocalizedText;
import jakarta.validation.constraints.NotNull;
import java.util.Locale;

public record ReferenceResponse(
        @NotNull String code, @NotNull String label) {

    public static ReferenceResponse translatedFrom(String code, LocalizedText label, Locale language) {
        return new ReferenceResponse(code, label.translatedTo(language));
    }
}
