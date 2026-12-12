package com.resumescreening.service;

import com.resumescreening.exception.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;

/** Extracts plain text from PDF and DOCX uploads. Scanned (image-only) documents are not supported (no OCR). */
@Component
public class ResumeTextExtractor {

    public static final int MAX_CHARS = 100_000;

    public String extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("The uploaded file is empty.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("The uploaded file could not be read.");
        }

        String text;
        try {
            if (name.endsWith(".pdf") && startsWith(bytes, '%', 'P', 'D', 'F')) {
                text = readPdf(bytes);
            } else if (name.endsWith(".docx") && startsWith(bytes, 'P', 'K')) {
                text = readDocx(bytes);
            } else {
                throw ApiException.badRequest("Unsupported or corrupted file. Upload a PDF or DOCX resume.");
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) {
                throw api;
            }
            throw ApiException.unprocessable("The document could not be parsed. It may be corrupted or password-protected.");
        }

        text = text == null ? "" : text.replace('\u0000', ' ').strip();
        if (text.isEmpty()) {
            throw ApiException.unprocessable(
                    "No text could be extracted. Scanned or image-only resumes are not supported (OCR is not implemented).");
        }
        return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text;
    }

    private static boolean startsWith(byte[] bytes, char... magic) {
        if (bytes.length < magic.length) {
            return false;
        }
        for (int i = 0; i < magic.length; i++) {
            if (bytes[i] != (byte) magic[i]) {
                return false;
            }
        }
        return true;
    }

    private static String readPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private static String readDocx(byte[] bytes) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }
}
