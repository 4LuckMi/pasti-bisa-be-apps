package com.pasti_bisa.backend;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import com.pasti_bisa.backend.modules.content.adapter.out.excel.PoiWorkbookParser;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.SheetMapping;
import static org.assertj.core.api.Assertions.*;
/** Run explicitly with WORKBOOK_SAMPLE pointing to the read-only user fixture. */
@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="WORKBOOK_SAMPLE",matches=".+")
class WorkbookSampleCompatibilityTests {
 @Test void sampleImagesRemainLinkedToTheirRows()throws Exception{
  String filename=System.getenv("WORKBOOK_SAMPLE");assertThat(filename).as("Set WORKBOOK_SAMPLE for this explicit fixture test").isNotBlank();
  Path path=Path.of(filename);byte[] before=Files.readAllBytes(path);
  var parsed=new PoiWorkbookParser().parse(path,List.of(new SheetMapping("to(paket-5)",UUID.randomUUID())));
  long rows=parsed.stream().mapToLong(s->s.rows().size()).sum(),images=parsed.stream().flatMap(s->s.rows().stream()).mapToLong(r->r.content().images().size()).sum();
  assertThat(rows).isPositive();assertThat(images).isEqualTo(52);assertThat(Files.readAllBytes(path)).isEqualTo(before);
  System.out.println("USER_FIXTURE rows="+rows+" imagePlacements="+images+" invalidRows="+parsed.stream().flatMap(s->s.rows().stream()).filter(r->!r.errors().isEmpty()).count());
  System.out.println("USER_FIXTURE_ERRORS "+parsed.stream().flatMap(s->s.rows().stream()).flatMap(r->r.errors().stream()).collect(java.util.stream.Collectors.groupingBy(x->x,java.util.stream.Collectors.counting())));
  assertThat(parsed.stream().flatMap(s->s.rows().stream()).mapToLong(r->r.images().size()).sum()).isEqualTo(23);
 }
}
