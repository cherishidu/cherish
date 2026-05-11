package com.childcare.voice.service;

import com.childcare.voice.dao.IMaterialUploadRepository;
import com.childcare.voice.dto.MaterialUploadResponseDTO;
import com.childcare.voice.entity.MaterialUpload;
import com.childcare.voice.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 学习资料上传服务
 */
@Service
@RequiredArgsConstructor
public class MaterialUploadService {

    private static final long MAX_FILE_SIZE = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "xlsx", "xls", "csv", "txt", "md", "pdf", "doc", "docx", "png", "jpg", "jpeg"
    );

    private final IMaterialUploadRepository materialUploadRepository;
    private final JdbcTemplate jdbcTemplate;
    private final TextRankKeywordService textRankKeywordService;

    @Value("${app.upload.material-dir:uploads/materials}")
    private String materialDir;

    @Transactional
    public MaterialUploadResponseDTO uploadMaterial(
            MultipartFile file,
            Long userId,
            String expectedRole,
            Long targetChildId,
            String title,
            String description
    ) {
        validateUploadFile(file);

        UserContext userContext = loadUserContext(userId);
        validateRole(expectedRole, userContext.role());

        Long finalTargetChildId = resolveTargetChildId(userContext, targetChildId);
        String originalFileName = Objects.requireNonNullElse(file.getOriginalFilename(), "unknown_file");
        String extension = getExtension(originalFileName);
        byte[] bytes = getFileBytes(file);
        String uploadBatchNo = generateUniqueMaterialNo(userContext.role());
        String storedFileName = uploadBatchNo + (StringUtils.hasText(extension) ? "." + extension : "");
        Path localFilePath = buildStoragePath(storedFileName);

        try {
            Files.createDirectories(localFilePath.getParent());
            file.transferTo(localFilePath.toFile());
        } catch (IOException e) {
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }

        List<TemplateMaterialRow> templateRows = parseTemplateRows(bytes, extension);
        if (Set.of("xlsx", "xls", "csv").contains(extension) && templateRows.isEmpty()) {
            throw new BusinessException(
                    "Excel/CSV 导入失败：未识别到可导入数据。请确认表头包含 title,file_url,parsed_text,upload_time 且至少有一行数据"
            );
        }
        if (!templateRows.isEmpty()) {
            List<MaterialUpload> batch = new ArrayList<>();
            for (int i = 0; i < templateRows.size(); i++) {
                TemplateMaterialRow row = templateRows.get(i);
                String rowMaterialNo = generateUniqueMaterialNo(userContext.role());
                String rowTitle = StringUtils.hasText(row.title()) ? row.title().trim() : "导入资料-" + (i + 1);
                String rowFileUrl = StringUtils.hasText(row.fileUrl()) ? row.fileUrl().trim() : "/files/upload/" + storedFileName;
                String rowParsedText = row.parsedText();
                if (StringUtils.hasText(description)) {
                    rowParsedText = (StringUtils.hasText(rowParsedText) ? rowParsedText + "\n" : "") + "description: " + description.trim();
                }
                rowParsedText = textRankKeywordService.enrichParsedTextWithKeywords(rowParsedText);

                MaterialUpload upload = MaterialUpload.builder()
                        .materialNo(rowMaterialNo)
                        .uploaderId(userContext.id())
                        .uploaderRole(userContext.role())
                        .targetChildId(finalTargetChildId)
                        .title(rowTitle)
                        .fileUrl(rowFileUrl)
                        .parsedText(rowParsedText)
                        .uploadTime(row.uploadTime() != null ? row.uploadTime() : LocalDateTime.now())
                        .build();
                batch.add(upload);
            }

            List<MaterialUpload> saved = materialUploadRepository.saveAll(batch);
            MaterialUpload first = saved.get(0);
            return MaterialUploadResponseDTO.builder()
                    .id(first.getId())
                    .materialNo(first.getMaterialNo())
                    .uploaderId(first.getUploaderId())
                    .uploaderRole(first.getUploaderRole())
                    .targetChildId(first.getTargetChildId())
                    .title("批量导入成功")
                    .fileUrl("/files/upload/" + storedFileName)
                    .uploadTime(LocalDateTime.now())
                    .importedCount(saved.size())
                    .build();
        }

        String finalTitle = StringUtils.hasText(title) ? title.trim() : stripExtension(originalFileName);
        String parsedText = extractContent(bytes, originalFileName, extension, description);
        parsedText = textRankKeywordService.enrichParsedTextWithKeywords(parsedText);
        String fileUrl = "/files/upload/" + storedFileName;
        String materialNo = generateUniqueMaterialNo(userContext.role());

        MaterialUpload upload = MaterialUpload.builder()
                .materialNo(materialNo)
                .uploaderId(userContext.id())
                .uploaderRole(userContext.role())
                .targetChildId(finalTargetChildId)
                .title(finalTitle)
                .fileUrl(fileUrl)
                .parsedText(parsedText)
                .uploadTime(LocalDateTime.now())
                .build();

        MaterialUpload saved = materialUploadRepository.save(upload);
        return MaterialUploadResponseDTO.builder()
                .id(saved.getId())
                .materialNo(saved.getMaterialNo())
                .uploaderId(saved.getUploaderId())
                .uploaderRole(saved.getUploaderRole())
                .targetChildId(saved.getTargetChildId())
                .title(saved.getTitle())
                .fileUrl(saved.getFileUrl())
                .uploadTime(saved.getUploadTime())
                .importedCount(1)
                .build();
    }

    private void validateUploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("文件大小不能超过10MB");
        }

        String extension = getExtension(file.getOriginalFilename());
        if (!StringUtils.hasText(extension) || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("不支持的文件类型，当前仅支持: " + String.join(", ", ALLOWED_EXTENSIONS));
        }
    }

    private UserContext loadUserContext(Long userId) {
        if (userId == null) {
            throw new BusinessException("请传入 userId");
        }

        String sql = "SELECT id, username, role, child_id FROM `user` WHERE id = ?";
        List<UserContext> users = jdbcTemplate.query(sql, (rs, rowNum) -> new UserContext(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("role"),
                rs.getObject("child_id") == null ? null : rs.getLong("child_id")
        ), userId);

        if (users.isEmpty()) {
            throw new BusinessException("用户不存在，userId=" + userId);
        }

        UserContext user = users.get(0);
        if (!Set.of("student", "parent", "teacher").contains(user.role())) {
            throw new BusinessException("用户角色不合法: " + user.role());
        }
        return user;
    }

    private void validateRole(String expectedRole, String actualRole) {
        if (!StringUtils.hasText(expectedRole)) {
            return;
        }
        if (!expectedRole.equalsIgnoreCase(actualRole)) {
            throw new BusinessException("用户角色与接口不匹配，用户实际角色=" + actualRole);
        }
    }

    private Long resolveTargetChildId(UserContext userContext, Long requestTargetChildId) {
        String role = userContext.role();
        if ("student".equals(role)) {
            return userContext.id();
        }
        if ("parent".equals(role)) {
            if (requestTargetChildId != null) {
                return requestTargetChildId;
            }
            return userContext.childId();
        }
        return requestTargetChildId;
    }

    private String generateUniqueMaterialNo(String role) {
        String roleCode = switch (role) {
            case "student" -> "STU";
            case "parent" -> "PAR";
            case "teacher" -> "TEA";
            default -> "UNK";
        };
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

        for (int i = 0; i < 10; i++) {
            String randomTail = String.format("%04d", new Random().nextInt(10000));
            String materialNo = "MAT-" + roleCode + "-" + LocalDateTime.now().format(formatter) + "-" + randomTail;
            if (materialUploadRepository.findByMaterialNo(materialNo).isEmpty()) {
                return materialNo;
            }
        }
        throw new BusinessException("生成资料编号失败，请重试");
    }

    private Path buildStoragePath(String storedFileName) {
        return Paths.get(materialDir).toAbsolutePath().normalize().resolve(storedFileName);
    }

    private String extractContent(byte[] bytes, String filename, String extension, String description) {
        String content;
        if ("xlsx".equals(extension) || "xls".equals(extension)) {
            content = parseExcel(bytes);
        } else if ("csv".equals(extension)) {
            content = parseCsv(bytes);
        } else if (Set.of("txt", "md").contains(extension)) {
            content = new String(bytes, StandardCharsets.UTF_8);
        } else {
            content = "binary_file:" + Objects.requireNonNullElse(filename, "unknown");
        }

        if (StringUtils.hasText(description)) {
            return "description: " + description.trim() + "\n" + content;
        }
        return content;
    }

    private byte[] getFileBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传文件失败: " + e.getMessage());
        }
    }

    private List<TemplateMaterialRow> parseTemplateRows(byte[] bytes, String extension) {
        if ("xlsx".equals(extension) || "xls".equals(extension)) {
            return parseTemplateRowsFromExcel(bytes);
        }
        if ("csv".equals(extension)) {
            return parseTemplateRowsFromCsv(bytes);
        }
        return Collections.emptyList();
    }

    private String parseExcel(byte[] bytes) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            DataFormatter formatter = new DataFormatter();
            StringBuilder sb = new StringBuilder();

            int maxRows = 300;
            int maxCols = 20;
            for (Sheet sheet : workbook) {
                sb.append("[Sheet] ").append(sheet.getSheetName()).append("\n");
                int rowCount = 0;
                for (Row row : sheet) {
                    if (rowCount++ >= maxRows) {
                        sb.append("...truncated rows...\n");
                        break;
                    }

                    List<String> cells = new ArrayList<>();
                    int last = Math.min(row.getLastCellNum(), maxCols);
                    if (last < 0) {
                        continue;
                    }

                    for (int i = 0; i < last; i++) {
                        Cell cell = row.getCell(i, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                        cells.add(formatter.formatCellValue(cell));
                    }
                    sb.append(cells.stream().collect(Collectors.joining(","))).append("\n");
                }
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException("Excel 解析失败: " + e.getMessage());
        }
    }

    private String parseCsv(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
            String line;
            int limit = 1000;
            int count = 0;
            while ((line = reader.readLine()) != null) {
                if (count++ >= limit) {
                    sb.append("...truncated lines...\n");
                    break;
                }
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            throw new BusinessException("CSV 解析失败: " + e.getMessage());
        }
    }

    private List<TemplateMaterialRow> parseTemplateRowsFromExcel(byte[] bytes) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            DataFormatter formatter = new DataFormatter();
            for (Sheet sheet : workbook) {
                Row header = sheet.getRow(0);
                if (header == null) {
                    continue;
                }
                Map<String, Integer> indexMap = buildHeaderIndexMap(header, formatter);
                if (!isTemplateHeader(indexMap.keySet())) {
                    continue;
                }

                List<TemplateMaterialRow> rows = new ArrayList<>();
                for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                    Row row = sheet.getRow(i);
                    if (row == null) {
                        continue;
                    }

                    String title = getCellByHeader(row, indexMap, "title", formatter);
                    String fileUrl = getCellByHeader(row, indexMap, "file_url", formatter);
                    String parsedText = getCellByHeader(row, indexMap, "parsed_text", formatter);
                    LocalDateTime uploadTime = getUploadTimeFromRow(row, indexMap, formatter);

                    if (!StringUtils.hasText(title) && !StringUtils.hasText(fileUrl) && !StringUtils.hasText(parsedText)) {
                        continue;
                    }
                    rows.add(new TemplateMaterialRow(title, fileUrl, parsedText, uploadTime));
                }
                return rows;
            }
            return Collections.emptyList();
        } catch (Exception e) {
            throw new BusinessException("Excel 模板解析失败: " + e.getMessage());
        }
    }

    private List<TemplateMaterialRow> parseTemplateRowsFromCsv(byte[] bytes) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (!StringUtils.hasText(headerLine)) {
                return Collections.emptyList();
            }
            String[] headers = headerLine.split(",", -1);
            Map<String, Integer> indexMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                indexMap.put(headers[i].trim().toLowerCase(), i);
            }
            if (!isTemplateHeader(indexMap.keySet())) {
                return Collections.emptyList();
            }

            List<TemplateMaterialRow> rows = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] cols = line.split(",", -1);
                String title = getCsvValue(cols, indexMap, "title");
                String fileUrl = getCsvValue(cols, indexMap, "file_url");
                String parsedText = getCsvValue(cols, indexMap, "parsed_text");
                LocalDateTime uploadTime = parseDateTime(getCsvValue(cols, indexMap, "upload_time"));
                if (!StringUtils.hasText(title) && !StringUtils.hasText(fileUrl) && !StringUtils.hasText(parsedText)) {
                    continue;
                }
                rows.add(new TemplateMaterialRow(title, fileUrl, parsedText, uploadTime));
            }
            return rows;
        } catch (IOException e) {
            throw new BusinessException("CSV 模板解析失败: " + e.getMessage());
        }
    }

    private Map<String, Integer> buildHeaderIndexMap(Row header, DataFormatter formatter) {
        Map<String, Integer> map = new HashMap<>();
        int last = header.getLastCellNum();
        for (int i = 0; i < last; i++) {
            Cell cell = header.getCell(i, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
            String key = formatter.formatCellValue(cell);
            if (StringUtils.hasText(key)) {
                map.put(key.trim().toLowerCase(), i);
            }
        }
        return map;
    }

    private boolean isTemplateHeader(Set<String> headers) {
        return headers.contains("title")
                && headers.contains("file_url")
                && headers.contains("parsed_text")
                && headers.contains("upload_time");
    }

    private String getCellByHeader(Row row, Map<String, Integer> indexMap, String key, DataFormatter formatter) {
        Integer idx = indexMap.get(key);
        if (idx == null) {
            return null;
        }
        Cell cell = row.getCell(idx, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        String value = formatter.formatCellValue(cell);
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private LocalDateTime getUploadTimeFromRow(Row row, Map<String, Integer> indexMap, DataFormatter formatter) {
        Integer idx = indexMap.get("upload_time");
        if (idx == null) {
            return null;
        }
        Cell cell = row.getCell(idx, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        if (cell == null) {
            return null;
        }

        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            try {
                return cell.getLocalDateTimeCellValue();
            } catch (Exception ignore) {
                return cell.getDateCellValue().toInstant()
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDateTime();
            }
        }
        String text = formatter.formatCellValue(cell);
        return parseDateTime(text);
    }

    private String getCsvValue(String[] cols, Map<String, Integer> idxMap, String key) {
        Integer idx = idxMap.get(key);
        if (idx == null || idx < 0 || idx >= cols.length) {
            return null;
        }
        String v = cols[idx];
        return StringUtils.hasText(v) ? v.trim() : null;
    }

    private LocalDateTime parseDateTime(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        List<DateTimeFormatter> formatters = List.of(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ISO_LOCAL_DATE_TIME
        );
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDateTime.parse(text.trim(), formatter);
            } catch (DateTimeParseException ignore) {
            }
        }
        try {
            return LocalDate.parse(text.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay();
        } catch (DateTimeParseException ignore) {
            return null;
        }
    }

    private String getExtension(String filename) {
        if (!StringUtils.hasText(filename) || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }

    private String stripExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "未命名资料";
        }
        int index = filename.lastIndexOf('.');
        return index > 0 ? filename.substring(0, index) : filename;
    }

    private record UserContext(Long id, String username, String role, Long childId) {
    }

    private record TemplateMaterialRow(String title, String fileUrl, String parsedText, LocalDateTime uploadTime) {
    }
}
