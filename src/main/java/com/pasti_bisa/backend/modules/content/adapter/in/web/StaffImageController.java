package com.pasti_bisa.backend.modules.content.adapter.in.web;
import java.io.IOException;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.pasti_bisa.backend.modules.content.application.*;
@RestController @RequestMapping("/api/v1/staff/assets") @PreAuthorize("hasRole('QUESTION_STAFF')")
public class StaffImageController {
    private final QuestionImageRepository images;private final ImportFileStorage storage;
    public StaffImageController(QuestionImageRepository images,ImportFileStorage storage){this.images=images;this.storage=storage;}
    @GetMapping("/{id}") public ResponseEntity<InputStreamResource> image(@PathVariable UUID id)throws IOException{
        var file=images.file(id);return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.mime())).cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options","nosniff").body(new InputStreamResource(storage.open(new StoredFileLocation(file.provider(),file.path()))));
    }
}
