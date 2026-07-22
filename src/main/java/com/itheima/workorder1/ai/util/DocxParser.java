package com.itheima.workorder1.ai.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * .docx 文档解析器
 * 提取 Word 文档中的纯文本内容，用于导入知识库
 */
@Slf4j
public class DocxParser {

    /**
     * 从文件路径解析 docx，返回纯文本内容
     */
    public static String parseFromPath(Path filePath) throws IOException {
        try (InputStream is = Files.newInputStream(filePath);
             XWPFDocument doc = new XWPFDocument(is)) {
            return parseDocument(doc);
        }
    }

    /**
     * 从 InputStream 解析 docx（用于 MultipartFile）
     */
    public static String parseFromStream(InputStream inputStream) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(inputStream)) {
            return parseDocument(doc);
        }
    }

    /**
     * 提取标题：取第一个非空段落的前 200 个字符作为默认标题
     */
    public static String extractDefaultTitle(String content) {
        if (content == null || content.isEmpty()) return "未命名文档";
        String firstLine = content.split("\n")[0].trim();
        if (firstLine.length() > 200) {
            firstLine = firstLine.substring(0, 200);
        }
        return firstLine.isEmpty() ? "未命名文档" : firstLine;
    }

    /**
     * 提取摘要：取内容前 500 个字符
     */
    public static String extractSummary(String content) {
        if (content == null || content.isEmpty()) return "";
        String summary = content.length() > 500 ? content.substring(0, 500) : content;
        return summary.replace("\n", " ").trim();
    }

    /**
     * 将文档段落拼接为 Markdown 格式文本
     */
    private static String parseDocument(XWPFDocument doc) {
        StringBuilder sb = new StringBuilder();
        for (XWPFParagraph para : doc.getParagraphs()) {
            String text = para.getText().trim();
            if (text.isEmpty()) {
                if (sb.length() > 0 && !sb.toString().endsWith("\n\n")) {
                    sb.append("\n\n");
                }
                continue;
            }

            // 根据段落样式加 Markdown 标记
            String style = para.getStyle();
            if (style != null && style.contains("Heading")) {
                int level = 1;
                try {
                    level = Integer.parseInt(style.replaceAll("\\D", ""));
                } catch (NumberFormatException ignored) {}
                level = Math.min(level, 3);
                sb.append("#".repeat(level)).append(" ").append(text).append("\n\n");
            } else if (text.startsWith("- ") || text.startsWith("• ") || text.startsWith("* ")) {
                sb.append("- ").append(text.replaceFirst("^[-•*]\\s*", "")).append("\n");
            } else if (text.matches("^\\d+[\\.\\)、].*")) {
                sb.append(text).append("\n");
            } else {
                sb.append(text).append("\n\n");
            }
        }
        log.info("[DocxParser] 解析完成，总长度: {} 字符", sb.length());
        return sb.toString().trim();
    }
}
