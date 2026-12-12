package com.resumescreening.service;

import com.resumescreening.domain.JobProfile;
import com.resumescreening.domain.Screening;
import com.resumescreening.domain.ScreeningSource;
import com.resumescreening.dto.CsvImportResponse;
import com.resumescreening.exception.ApiException;
import com.resumescreening.repository.ScreeningRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bulk-screens candidates from a CSV with the same layout as the project's dataset
 * (columns: Skills and CGPA are required; Resume is optional free text).
 */
@Service
public class CsvImportService {

    static final int MAX_ROWS = 1000;
    private static final int MAX_ERRORS_REPORTED = 20;

    private final ScreeningRepository screenings;
    private final JobProfileService jobProfiles;
    private final ScreeningService screeningService;

    public CsvImportService(ScreeningRepository screenings, JobProfileService jobProfiles,
                            ScreeningService screeningService) {
        this.screenings = screenings;
        this.jobProfiles = jobProfiles;
        this.screeningService = screeningService;
    }

    @Transactional
    public CsvImportResponse importCsv(MultipartFile file, Long jobProfileId) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("The uploaded CSV file is empty.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".csv")) {
            throw ApiException.badRequest("Upload a .csv file.");
        }
        JobProfile job = jobProfiles.getEntity(jobProfileId);

        String content;
        try {
            content = new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw ApiException.badRequest("The CSV file could not be read.");
        }
        if (content.startsWith("﻿")) {
            content = content.substring(1);
        }

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .build();

        List<Screening> batch = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int skipped = 0;

        try (CSVParser parser = format.parse(new StringReader(content))) {
            if (!hasIgnoreCase(parser, "skills") || !hasIgnoreCase(parser, "cgpa")) {
                throw ApiException.badRequest("The CSV must contain 'Skills' and 'CGPA' columns.");
            }
            boolean hasResume = hasIgnoreCase(parser, "resume");

            for (CSVRecord row : parser) {
                if (batch.size() + skipped >= MAX_ROWS) {
                    throw ApiException.badRequest("The CSV has more than " + MAX_ROWS + " rows.");
                }
                long line = row.getRecordNumber() + 1;
                String skills = value(row, "skills");
                String cgpaRaw = value(row, "cgpa");

                BigDecimal cgpa;
                try {
                    cgpa = new BigDecimal(cgpaRaw).setScale(2, RoundingMode.HALF_UP);
                } catch (NumberFormatException e) {
                    skipped++;
                    addError(errors, "Row " + line + ": invalid CGPA '" + cgpaRaw + "'.");
                    continue;
                }
                if (cgpa.signum() < 0 || cgpa.compareTo(BigDecimal.TEN) > 0) {
                    skipped++;
                    addError(errors, "Row " + line + ": CGPA " + cgpa.toPlainString() + " is outside 0-10.");
                    continue;
                }
                String headline = hasResume ? value(row, "resume") : "";
                String text = (headline + "\n" + skills).strip();
                if (text.isEmpty()) {
                    skipped++;
                    addError(errors, "Row " + line + ": no skills or resume text.");
                    continue;
                }

                Screening s = screeningService.build(job, text, cgpa);
                s.setSource(ScreeningSource.CSV_IMPORT);
                s.setCandidateName(candidateName(headline, row.getRecordNumber()));
                s.setFileName(truncate(file.getOriginalFilename()));
                s.setDetectedLanguage("en");
                s.setTranslated(false);
                s.setResumeText(text);
                batch.add(s);
            }
        } catch (IOException e) {
            throw ApiException.badRequest("The CSV could not be parsed: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("The CSV could not be parsed: " + e.getMessage());
        }

        screenings.saveAll(batch);
        return new CsvImportResponse(batch.size(), skipped, errors);
    }

    private static boolean hasIgnoreCase(CSVParser parser, String column) {
        return parser.getHeaderNames().stream().anyMatch(h -> h.equalsIgnoreCase(column));
    }

    private static String value(CSVRecord row, String column) {
        // header lookup is case-insensitive because of setIgnoreHeaderCase(true)
        if (!row.isMapped(column) || !row.isSet(column)) {
            return "";
        }
        String v = row.get(column);
        return v == null ? "" : v.trim();
    }

    /** Dataset rows have no names; use the role headline ("backend developer skilled in ...") plus the row number. */
    private static String candidateName(String headline, long rowNumber) {
        String role = "";
        int idx = headline.toLowerCase(Locale.ROOT).indexOf(" skilled in");
        if (idx > 0) {
            role = headline.substring(0, idx).trim();
        }
        if (!role.isEmpty()) {
            role = Character.toUpperCase(role.charAt(0)) + role.substring(1);
            return truncateName(role + " #" + rowNumber);
        }
        return "Candidate #" + rowNumber;
    }

    private static String truncateName(String n) {
        return n.length() <= 150 ? n : n.substring(0, 150);
    }

    private static String truncate(String n) {
        return n == null ? null : (n.length() <= 255 ? n : n.substring(0, 255));
    }

    private static void addError(List<String> errors, String message) {
        if (errors.size() < MAX_ERRORS_REPORTED) {
            errors.add(message);
        }
    }
}
