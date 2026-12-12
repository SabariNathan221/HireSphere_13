package com.resumescreening.web;

import com.resumescreening.domain.ScreeningStatus;
import com.resumescreening.dto.CsvImportResponse;
import com.resumescreening.dto.PageResponse;
import com.resumescreening.dto.ScreeningResponse;
import com.resumescreening.service.CsvImportService;
import com.resumescreening.service.ScreeningService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/screenings")
public class ScreeningController {

    private final ScreeningService screeningService;
    private final CsvImportService csvImportService;

    public ScreeningController(ScreeningService screeningService, CsvImportService csvImportService) {
        this.screeningService = screeningService;
        this.csvImportService = csvImportService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ScreeningResponse screen(@RequestParam("file") MultipartFile file,
                                    @RequestParam("jobProfileId") Long jobProfileId) {
        return screeningService.screenFile(file, jobProfileId);
    }

    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportResponse importCsv(@RequestParam("file") MultipartFile file,
                                       @RequestParam("jobProfileId") Long jobProfileId) {
        return csvImportService.importCsv(file, jobProfileId);
    }

    @GetMapping
    public PageResponse<ScreeningResponse> search(
            @RequestParam(required = false) ScreeningStatus status,
            @RequestParam(required = false) Long jobProfileId,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) String decision,
            @RequestParam(required = false) String eligibility,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) Integer maxScore,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "false") boolean ascending,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return screeningService.search(new ScreeningService.Filter(status, jobProfileId, query, decision, eligibility,
                minScore, maxScore, null, null), skill, sort, ascending, page, size);
    }

    @GetMapping("/{id}")
    public ScreeningResponse get(@PathVariable Long id) {
        return screeningService.get(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        screeningService.delete(id);
    }
}
