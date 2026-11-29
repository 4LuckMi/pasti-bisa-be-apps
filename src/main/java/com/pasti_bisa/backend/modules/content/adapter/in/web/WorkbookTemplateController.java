package com.pasti_bisa.backend.modules.content.adapter.in.web;
import java.io.IOException;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.content.application.WorkbookTemplateService;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookTemplateDtos.*;
@RestController @RequestMapping("/api/v1/staff/workbook-templates") @PreAuthorize("hasRole('QUESTION_STAFF')")
public class WorkbookTemplateController {
 private final WorkbookTemplateService service;
 public WorkbookTemplateController(WorkbookTemplateService service){this.service=service;}
 @GetMapping public List<TemplateVersion> list(@RequestParam UUID examTypeId){return service.available(examTypeId);}
 @GetMapping("/{id}") public TemplateVersion get(@PathVariable UUID id){return service.get(id);}
 @GetMapping("/{id}/download") public ResponseEntity<byte[]> download(@PathVariable UUID id)throws IOException{
  return ResponseEntity.ok().contentType(MediaType.parseMediaType(WorkbookImportController.XLSX)).cacheControl(CacheControl.noStore()).header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=question-template.xlsx").body(service.download(id));
 }
}
