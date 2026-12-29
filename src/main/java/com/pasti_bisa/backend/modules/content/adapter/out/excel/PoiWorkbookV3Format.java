package com.pasti_bisa.backend.modules.content.adapter.out.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import com.pasti_bisa.backend.modules.content.application.WorkbookParser.TemplateWorkbookV2;
import com.pasti_bisa.backend.modules.content.application.WorkbookV3Format;
import com.pasti_bisa.backend.modules.content.application.dto.WorkbookDtos.*;
import com.pasti_bisa.backend.shared.web.BusinessException;

@Component
public class PoiWorkbookV3Format implements WorkbookV3Format {
    private interface WorkbookAction<T> {
        T apply(XSSFWorkbook workbook) throws IOException;
    }

    @Override
    public byte[] template(TemplateWorkbookV2 definition) throws IOException {
        try (var workbook = new XSSFWorkbook()) {
            new WorkbookV3Writer(workbook, definition).write();
            return bytes(workbook);
        }
    }

    @Override
    public PackageInfo packageInfo(Path path) throws IOException {
        return open(path, workbook -> new WorkbookV3Reader(workbook).packageInfo());
    }

    @Override
    public List<ParsedSheet> parse(Path path, TemplateWorkbookV2 definition) throws IOException {
        return open(path, workbook -> new WorkbookV3Reader(workbook).read(definition));
    }

    @Override
    public byte[] annotate(Path path, List<CandidateIssues> rows) throws IOException {
        return open(path, workbook -> {
            new WorkbookV3Annotator(workbook).annotate(rows);
            return bytes(workbook);
        });
    }

    private static <T> T open(Path path, WorkbookAction<T> action) throws IOException {
        PoiWorkbookParser.preflight(path);
        try (var input = Files.newInputStream(path); var workbook = new XSSFWorkbook(input)) {
            return action.apply(workbook);
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(400, "INVALID_WORKBOOK", "File Excel rusak atau formatnya tidak didukung.");
        }
    }

    private static byte[] bytes(XSSFWorkbook workbook) throws IOException {
        var output = new ByteArrayOutputStream();
        workbook.write(output);
        return output.toByteArray();
    }
}
