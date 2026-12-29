package com.pasti_bisa.backend.modules.content.domain;
import java.math.BigDecimal;
import java.util.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
/** Strictly reads explicit answer payloads. It never infers a key from explanation text. */
public final class AnswerKeyParser {
 private static final JsonMapper JSON=JsonMapper.builder().build();
 private AnswerKeyParser(){}
 public record Key(List<String> codes,String answerType,boolean valid,JsonNode payload){}
 public static Key parse(String raw){return parse(raw,null,null);}
 public static Key parse(String raw,String requestedType,String toleranceRaw){
  String value=raw==null?"":raw.trim().toUpperCase(Locale.ROOT);
  String kind=requestedType==null||requestedType.isBlank()?null:requestedType.trim().toUpperCase(Locale.ROOT);
  if("NUMERIC_SHORT_ANSWER".equals(kind)){
   try{var number=decimal(raw);var tolerance=toleranceRaw==null||toleranceRaw.isBlank()?BigDecimal.ZERO:decimal(toleranceRaw);
    if(tolerance.signum()<0)return new Key(List.of(),kind,false,null);
    return new Key(List.of(),kind,true,JSON.createObjectNode().put("value",number).put("tolerance",tolerance));
   }catch(Exception invalid){return new Key(List.of(),kind,false,null);}
  }
  if("TRUE_FALSE_MATRIX".equals(kind)){
   var payload=JSON.createObjectNode();
   for(var entry:value.split("\\s*[;,]\\s*")){var parts=entry.split("\\s*=\\s*");
    if(parts.length!=2||!parts[0].matches("[A-E]")||!List.of("TRUE","FALSE","BENAR","SALAH").contains(parts[1]))return new Key(List.of(),kind,false,null);
    payload.put(parts[0],List.of("TRUE","BENAR").contains(parts[1]));}
   return new Key(List.of(),kind,payload.size()>=2,payload);
  }
  if(isStatementTruthVector(value)){
   var values=value.split("\\s*[,;]\\s*");var codes=new ArrayList<String>();
   for(int index=0;index<values.length;index++)if(values[index].equals("BENAR"))codes.add(String.valueOf((char)('A'+index)));
   return new Key(List.copyOf(codes),codes.size()>1?(kind==null?"MULTIPLE_CHOICE":"MULTIPLE_CHOICE_EXACT"):"SINGLE_CHOICE",!codes.isEmpty(),null);
  }
  if(!value.matches("[A-E](?:\\s*(?:[,;]\\s*|\\s+)[A-E])*"))return new Key(List.of(),kind==null?"SINGLE_CHOICE":kind,false,null);
  var codes=Arrays.asList(value.split("[\\s,;]+"));
  if(new HashSet<>(codes).size()!=codes.size())return new Key(List.of(),kind==null?"SINGLE_CHOICE":kind,false,null);
  String inferred=codes.size()>1?"MULTIPLE_CHOICE_EXACT":"SINGLE_CHOICE";
  if(kind!=null&&!List.of(inferred,"MULTIPLE_CHOICE").contains(kind))return new Key(List.of(),kind,false,null);
  if(kind==null&&codes.size()>1)inferred="MULTIPLE_CHOICE";
  return new Key(List.copyOf(codes),kind==null?inferred:kind,true,null);
 }
 /** Satu koma dibaca sebagai koma desimal, misalnya 37,5. */
 private static BigDecimal decimal(String raw){
  String value=raw.trim();
  return new BigDecimal(value.matches("-?\\d+,\\d+")?value.replace(',','.'):value);
 }
 public static boolean isStatementTruthVector(String raw){
  String value=raw==null?"":raw.trim().toUpperCase(Locale.ROOT);
  return value.matches("(?:BENAR|SALAH)(?:\\s*[,;]\\s*(?:BENAR|SALAH)){3}");
 }
}
