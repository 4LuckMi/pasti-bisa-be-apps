package com.pasti_bisa.backend.modules.content.adapter.in.web;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springdoc.core.annotations.ParameterObject;
import com.pasti_bisa.backend.modules.content.application.UploadLifecycleService;
import com.pasti_bisa.backend.modules.content.application.dto.UploadLifecycleDtos.*;
import com.pasti_bisa.backend.shared.web.PageResponse;
@RestController @RequestMapping("/api/v1/staff") @PreAuthorize("hasAnyRole('QUESTION_STAFF','PLATFORM_ADMIN')")
public class UploadLifecycleController {
 private final UploadLifecycleService service;
 public UploadLifecycleController(UploadLifecycleService service){this.service=service;}
 @GetMapping("/upload-history") public PageResponse<UploadHistoryItem> history(Authentication a,@Valid @ParameterObject @ModelAttribute UploadHistoryQuery q){return service.history(a.getName(),q);}
 @GetMapping("/uploads/{id}/summary") @PreAuthorize("hasRole('QUESTION_STAFF')")
 public CollectionSummary summary(@PathVariable UUID id){return service.summary(id);}
 @PostMapping("/workbook-imports/{id}/trash") public UploadHistoryItem trashWorkbook(Authentication a,@PathVariable UUID id,@Valid @RequestBody UploadMutation b){return service.mutate(a.getName(),id,true,false,b);}
 @PostMapping("/workbook-imports/{id}/restore") public UploadHistoryItem restoreWorkbook(Authentication a,@PathVariable UUID id,@Valid @RequestBody UploadMutation b){return service.mutate(a.getName(),id,true,true,b);}
 @PostMapping("/imports/{id}/trash") public UploadHistoryItem trashPdf(Authentication a,@PathVariable UUID id,@Valid @RequestBody UploadMutation b){return service.mutate(a.getName(),id,false,false,b);}
 @PostMapping("/imports/{id}/restore") public UploadHistoryItem restorePdf(Authentication a,@PathVariable UUID id,@Valid @RequestBody UploadMutation b){return service.mutate(a.getName(),id,false,true,b);}
}
