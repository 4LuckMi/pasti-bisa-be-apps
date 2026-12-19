package com.pasti_bisa.backend.modules.content.application.dto;
import java.util.*;
import jakarta.validation.constraints.*;
public final class WorkbookTemplateDtos {
 private WorkbookTemplateDtos(){}
 public record TemplateSheetDefinition(int position,String sheetName,UUID subtestId,String subtestName){}
 public record TemplateVersion(UUID id,UUID examTypeId,int version,String status,int schemaVersion,List<String> headers,List<TemplateSheetDefinition> sheets) {
  public TemplateVersion(UUID id,UUID examTypeId,int version,String status,List<String> headers,List<TemplateSheetDefinition> sheets){this(id,examTypeId,version,status,1,headers,sheets);}
 }
 public record TemplateUpload(@NotNull UUID examTypeId,@NotNull @Min(1900) @Max(2200) Integer sourceYear,
   @NotBlank @Size(max=180) String sourceTitle,@NotBlank @Pattern(regexp="PRACTICE|TRYOUT|BOTH") String usageScope,@NotNull UUID templateVersionId){}
 public record TemplateScope(@Min(1900) @Max(2200) Integer sourceYear,@Size(max=180) String sourceTitle,
   @Pattern(regexp="PRACTICE|TRYOUT|BOTH") String usageScope){}
}
