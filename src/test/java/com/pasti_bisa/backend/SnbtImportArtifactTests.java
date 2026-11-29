package com.pasti_bisa.backend;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import com.pasti_bisa.backend.modules.content.adapter.out.excel.PoiWorkbookParser;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import static org.assertj.core.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="SNBT_OUTPUT",matches=".+")
class SnbtImportArtifactTests {
 @Test void allQuestionsAnswersScoresAndImagePlacementsSurviveTheSplit()throws Exception{
  var parser=new PoiWorkbookParser();
  var old=parser.parse(Path.of(System.getenv("SNBT_SOURCE")),List.of(new SheetMapping("to(paket-5)",UUID.randomUUID())));
  var names=List.of("PU","PPU","PBM","PK","LBI","LBE","PM");
  var result=parser.parse(Path.of(System.getenv("SNBT_OUTPUT")),names.stream().map(name->new SheetMapping(name,UUID.randomUUID())).toList(),true);
  assertThat(result.stream().map(ParsedSheet::name).toList()).isEqualTo(names);
  assertThat(result.stream().map(sheet->sheet.rows().size()).toList()).containsExactly(30,20,20,20,30,20,20);
  var original=old.stream().flatMap(sheet->sheet.rows().stream()).toList();var rows=result.stream().flatMap(sheet->sheet.rows().stream()).toList();
  assertThat(rows).hasSize(160);
  assertThat(rows.stream().mapToInt(row->row.content().images().size()).sum()).isEqualTo(52);
  assertThat(rows.stream().filter(row->!row.errors().isEmpty()).count()).isEqualTo(44);
  var oldImages=files(old);var newImages=files(result);
  for(int index=0;index<160;index++){
   var a=original.get(index);var b=rows.get(index);assertThat(b.code()).isEqualTo(a.code());assertThat(b.content().stemText()).isEqualTo(a.content().stemText());
   assertThat(b.content().explanation()).isEqualTo(a.content().explanation());assertThat(b.difficulty()).isEqualTo(a.difficulty());assertThat(b.content().shuffleAllowed()).isFalse();
   assertThat(b.errors()).containsExactlyInAnyOrderElementsOf(a.errors());assertThat(b.content().options()).hasSameSizeAs(a.content().options());
   for(int n=0;n<a.content().options().size();n++){var x=a.content().options().get(n);var y=b.content().options().get(n);
    assertThat(y.code()).isEqualTo(x.code());assertThat(y.text()).isEqualTo(x.text());assertThat(y.correct()).isEqualTo(x.correct());assertThat(y.weight()).isEqualByComparingTo(x.weight());}
   assertThat(b.content().images().stream().map(i->i.target()+":"+i.optionCode()+":"+i.position()+":"+newImages.get(i.fileId())).toList())
    .isEqualTo(a.content().images().stream().map(i->i.target()+":"+i.optionCode()+":"+i.position()+":"+oldImages.get(i.fileId())).toList());
  }
  System.out.println("SNBT_ARTIFACT_VALIDATED sheets=7 rows=160 images=52 reviewRows=44 multipleChoiceSupported=true");
 }
 private Map<UUID,String> files(List<ParsedSheet> sheets)throws Exception{
  var map=new HashMap<UUID,String>();for(var sheet:sheets)for(var row:sheet.rows())for(var image:row.images())map.put(image.id(),HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(image.bytes())));return map;
 }
}
