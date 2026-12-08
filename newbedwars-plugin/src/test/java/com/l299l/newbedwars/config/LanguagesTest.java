package com.l299l.newbedwars.config;

import com.l299l.newbedwars.config.properties.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class LanguagesTest {
    @AfterEach
    void tearDown() {
        Languages.reset();
        Properties.UseClientLocale = false;
        Properties.DefaultLanguage = "en";
    }

    @Test
    void bundledLanguagesComeFirstThenCustomOnesSorted() {
        Languages.set(List.of("zz", "pl", "en", "aa", "de"));
        assertEquals(List.of("en", "pl", "de", "aa", "zz"), Languages.codes());
    }

    @Test
    void englishIsAlwaysPresent() {
        Languages.set(List.of("pl"));
        assertEquals(List.of("en", "pl"), Languages.codes());
    }

    @Test
    void resolveAcceptsCodesAndAliases() {
        assertEquals("pl", Languages.resolve("PL"));
        assertEquals("pl", Languages.resolve("polish"));
        assertEquals("de", Languages.resolve("Deutsch"));
        assertEquals("ru", Languages.resolve("русский"));
        assertNull(Languages.resolve("klingon"));
        assertNull(Languages.resolve(" "));
    }

    @Test
    void customLanguageResolvesByCodeAndIsCompleted() {
        Languages.set(List.of("en", "tlh"));
        assertEquals("tlh", Languages.resolve("tlh"));
        assertTrue(Languages.completions().contains("tlh"));
        assertTrue(Languages.completions().contains("polish") || !Languages.exists("pl"));
        assertEquals("TLH", Languages.name("tlh"));
    }

    @Test
    void oldEnumNamesAreMigratedToCodes() {
        assertEquals("en", Languages.migrate("English"));
        assertEquals("pl", Languages.migrate("Polish"));
        assertEquals("de", Languages.migrate("GERMAN"));
        assertEquals("es", Languages.migrate("Spanish"));
        assertEquals("fr", Languages.migrate("French"));
        assertEquals("ru", Languages.migrate("Russian"));
        assertEquals("pl", Languages.migrate("pl"));
        assertEquals("tlh", Languages.migrate("Tlh"));
        assertNull(Languages.migrate(""));
        assertNull(Languages.migrate(null));
        assertNull(Languages.migrate("../etc"));
    }

    @Test
    void clientLocaleIsIgnoredByDefault() {
        Properties.DefaultLanguage = "en";
        assertEquals("en", Languages.initialFor(Locale.forLanguageTag("pl-PL")));
    }

    @Test
    void clientLocaleIsUsedWhenEnabledAndKnown() {
        Properties.UseClientLocale = true;
        assertEquals("pl", Languages.initialFor(Locale.forLanguageTag("pl-PL")));
        assertEquals("en", Languages.initialFor(Locale.forLanguageTag("ja-JP")));
        assertEquals("en", Languages.initialFor(null));
    }

    @Test
    void defaultCodeFallsBackToEnglishWhenConfiguredLanguageIsMissing() {
        Properties.DefaultLanguage = "xx";
        assertEquals("en", Languages.defaultCode());
        Properties.DefaultLanguage = "PL";
        assertEquals("pl", Languages.defaultCode());
    }

    @Test
    void nameFallsBackToBundledNames() {
        assertEquals("Polski", Languages.name("pl"));
    }
}
