package fr.cpe.sdmis.backend.shared.localization;

import java.util.List;
import java.util.Locale;

public final class SupportedLanguages {

    public static final Locale DEFAULT = Locale.FRENCH;
    public static final List<Locale> ALL = List.of(DEFAULT, Locale.ENGLISH);

    private SupportedLanguages() {}
}
