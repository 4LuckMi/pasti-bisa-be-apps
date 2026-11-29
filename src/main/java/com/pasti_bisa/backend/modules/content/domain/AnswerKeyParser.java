package com.pasti_bisa.backend.modules.content.domain;
import java.util.*;
/** Strictly reads explicit option codes. It never infers a key from explanation text. */
public final class AnswerKeyParser {
 private AnswerKeyParser(){}
 public record Key(List<String> codes,String answerType,boolean valid){}
 public static Key parse(String raw){
  String value=raw==null?"":raw.trim().toUpperCase(Locale.ROOT);
  if(isStatementTruthVector(value)){
   var values=value.split("\\s*[,;]\\s*");var codes=new ArrayList<String>();
   for(int index=0;index<values.length;index++)if(values[index].equals("BENAR"))codes.add(String.valueOf((char)('A'+index)));
   return new Key(List.copyOf(codes),codes.size()>1?"MULTIPLE_CHOICE":"SINGLE_CHOICE",!codes.isEmpty());
  }
  if(!value.matches("[A-E](?:\\s*(?:[,;]\\s*|\\s+)[A-E])*"))return new Key(List.of(),"SINGLE_CHOICE",false);
  var codes=Arrays.asList(value.split("[\\s,;]+"));
  if(new HashSet<>(codes).size()!=codes.size())return new Key(List.of(),"SINGLE_CHOICE",false);
  return new Key(List.copyOf(codes),codes.size()>1?"MULTIPLE_CHOICE":"SINGLE_CHOICE",true);
 }
 public static boolean isStatementTruthVector(String raw){
  String value=raw==null?"":raw.trim().toUpperCase(Locale.ROOT);
  return value.matches("(?:BENAR|SALAH)(?:\\s*[,;]\\s*(?:BENAR|SALAH)){3}");
 }
}
