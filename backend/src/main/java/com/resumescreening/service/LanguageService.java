package com.resumescreening.service;

import com.google.common.base.Optional;
import com.optimaize.langdetect.LanguageDetector;
import com.optimaize.langdetect.LanguageDetectorBuilder;
import com.optimaize.langdetect.i18n.LdLocale;
import com.optimaize.langdetect.ngram.NgramExtractors;
import com.optimaize.langdetect.profiles.LanguageProfile;
import com.optimaize.langdetect.profiles.LanguageProfileReader;
import com.optimaize.langdetect.text.CommonTextObjectFactories;
import com.optimaize.langdetect.text.TextObjectFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

/** Offline language detection (replacement for Python's langdetect). */
@Service
public class LanguageService {

    private static final Logger log = LoggerFactory.getLogger(LanguageService.class);
    public static final String UNKNOWN = "unknown";

    private final LanguageDetector detector;
    private final TextObjectFactory textObjectFactory = CommonTextObjectFactories.forDetectingOnLargeText();

    public LanguageService() {
        LanguageDetector built = null;
        try {
            List<LanguageProfile> profiles = new LanguageProfileReader().readAllBuiltIn();
            built = LanguageDetectorBuilder.create(NgramExtractors.standard())
                    .withProfiles(profiles)
                    .build();
        } catch (IOException | RuntimeException e) {
            log.warn("Language detection is unavailable", e);
        }
        this.detector = built;
    }

    public boolean isAvailable() {
        return detector != null;
    }

    /** Returns an ISO language code such as "en" or "fr", or "unknown". */
    public String detect(String text) {
        if (detector == null || text == null || text.isBlank()) {
            return UNKNOWN;
        }
        try {
            Optional<LdLocale> result = detector.detect(textObjectFactory.forText(text));
            return result.isPresent() ? result.get().getLanguage() : UNKNOWN;
        } catch (RuntimeException e) {
            log.warn("Language detection failed", e);
            return UNKNOWN;
        }
    }
}
