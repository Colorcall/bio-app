package cn.iocoder.yudao.framework.web.core.handler;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

/**
 * 安全文件上传处理器
 * 提供文件类型验证、MIME检查和文件签名验证
 */
@Component
@Slf4j
public class SecureFileUploadHandler {

    /**
     * 按类别允许的 MIME 类型
     */
    private static final Map<String, Set<String>> ALLOWED_TYPES;
    static {
        Map<String, Set<String>> m = new HashMap<>();
        m.put("image", new HashSet<>(Arrays.asList("image/jpeg", "image/png", "image/gif", "image/webp", "image/svg+xml", "image/bmp")));
        m.put("document", new HashSet<>(Arrays.asList("application/pdf", "application/msword",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.ms-excel",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "text/plain", "text/csv")));
        m.put("geo", new HashSet<>(Arrays.asList("application/geo+json", "application/json", "application/zip",
                "application/vnd.google-earth.kml+xml", "application/vnd.google-earth.kmz")));
        m.put("video", new HashSet<>(Arrays.asList("video/mp4", "video/webm", "video/quicktime", "video/x-msvideo")));
        m.put("audio", new HashSet<>(Arrays.asList("audio/mpeg", "audio/wav", "audio/ogg", "audio/webm")));
        ALLOWED_TYPES = Collections.unmodifiableMap(m);
    }

    /**
     * 文件签名（魔术字节）用于验证真实文件类型
     */
    private static final Map<String, byte[]> FILE_SIGNATURES;
    static {
        Map<String, byte[]> s = new HashMap<>();
        s.put("image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        s.put("image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        s.put("image/gif", new byte[]{0x47, 0x49, 0x46, 0x38});
        s.put("application/pdf", new byte[]{0x25, 0x50, 0x44, 0x46});
        s.put("application/zip", new byte[]{0x50, 0x4B, 0x03, 0x04});
        FILE_SIGNATURES = Collections.unmodifiableMap(s);
    }

    /**
     * 危险的文件扩展名
     */
    private static final Set<String> DANGEROUS_EXTENSIONS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            ".exe", ".bat", ".cmd", ".sh", ".ps1", ".vbs", ".js", ".jar",
            ".msi", ".dll", ".scr", ".com", ".pif", ".application", ".gadget",
            ".msp", ".hta", ".cpl", ".msc", ".ws", ".wsf", ".wsc", ".wsh",
            ".php", ".phtml", ".php3", ".php4", ".php5", ".asp", ".aspx", ".jsp"
    )));

    /**
     * 验证文件安全性
     *
     * @param file     上传的文件
     * @param category 文件类别 (image, document, geo, video, audio)
     * @throws ServiceException 如果文件不安全
     */
    public void validateFile(MultipartFile file, String category) throws ServiceException {
        if (file == null || file.isEmpty()) {
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), "文件不能为空");
        }

        String filename = file.getOriginalFilename();
        String contentType = file.getContentType();

        // 1. 检查文件名是否包含路径遍历字符
        validateFilename(filename);

        // 2. 检查危险扩展名
        validateExtension(filename);

        // 3. 检查 MIME 类型
        validateContentType(contentType, category);

        // 4. 验证文件签名（如果有签名规则）
        validateFileSignature(file, contentType);

        log.debug("[SecureFileUploadHandler] File validated: name={}, type={}, size={}",
                filename, contentType, file.getSize());
    }

    /**
     * 验证文件名
     */
    private void validateFilename(String filename) {
        if (filename == null) {
            return;
        }

        // 检查路径遍历
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            log.warn("[SecureFileUploadHandler] Path traversal detected in filename: {}", filename);
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), "文件名包含非法字符");
        }

        // 检查空字节注入
        if (filename.contains("\0")) {
            log.warn("[SecureFileUploadHandler] Null byte detected in filename");
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), "文件名包含非法字符");
        }
    }

    /**
     * 验证文件扩展名
     */
    private void validateExtension(String filename) {
        if (filename == null) {
            return;
        }

        String lowerFilename = filename.toLowerCase();
        for (String ext : DANGEROUS_EXTENSIONS) {
            if (lowerFilename.endsWith(ext)) {
                log.warn("[SecureFileUploadHandler] Dangerous extension detected: {}", filename);
                throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), 
                        "不允许上传此类型文件: " + ext);
            }
        }
    }

    /**
     * 验证 Content-Type
     */
    private void validateContentType(String contentType, String category) {
        if (contentType == null || category == null) {
            return; // 不强制验证
        }

        Set<String> allowedTypes = ALLOWED_TYPES.get(category);
        if (allowedTypes != null && !allowedTypes.contains(contentType)) {
            log.warn("[SecureFileUploadHandler] Content type not allowed: {} for category: {}", 
                    contentType, category);
            throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(),
                    "不允许的文件类型: " + contentType);
        }
    }

    /**
     * 验证文件签名
     */
    private void validateFileSignature(MultipartFile file, String contentType) {
        if (contentType == null) {
            return;
        }

        byte[] expectedSignature = FILE_SIGNATURES.get(contentType);
        if (expectedSignature == null) {
            return; // 没有签名规则，跳过验证
        }

        try {
            byte[] fileBytes = file.getBytes();
            if (fileBytes.length < expectedSignature.length) {
                log.warn("[SecureFileUploadHandler] File too small to validate signature");
                throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), 
                        "文件签名验证失败");
            }

            byte[] actualSignature = Arrays.copyOf(fileBytes, expectedSignature.length);
            if (!Arrays.equals(actualSignature, expectedSignature)) {
                log.warn("[SecureFileUploadHandler] File signature mismatch for: {}", 
                        file.getOriginalFilename());
                throw new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(),
                        "文件签名不匹配，可能为伪造文件");
            }
        } catch (IOException e) {
            log.error("[SecureFileUploadHandler] Failed to read file for signature validation", e);
            throw new ServiceException(GlobalErrorCodeConstants.INTERNAL_SERVER_ERROR.getCode(),
                    "文件读取失败");
        }
    }

    /**
     * 简单验证（不指定类别）
     */
    public void validateFile(MultipartFile file) {
        validateFile(file, null);
    }
}
