package cn.iocoder.yudao.module.webgis.biz.service.security;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.module.webgis.api.enums.ErrorCodeConstants.*;

/**
 * CQL Filter 安全验证器
 * 防止 CQL 注入攻击
 */
@Service
@Slf4j
public class CqlFilterValidator {

    private static final Set<String> ALLOWED_SPATIAL_OPERATORS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    "INTERSECTS", "CONTAINS", "WITHIN", "CROSSES", "TOUCHES",
                    "OVERLAPS", "DISJOINT", "DWITHIN", "BBOX", "EQUALS"
            ))
    );

    private static final Pattern INJECTION_PATTERN = Pattern.compile(
            "(?i)(;\\s*--|--\\s*$|/\\*|\\*/|xp_|exec\\s+|execute\\s+|" +
            "insert\\s+into|update\\s+.*\\s+set|delete\\s+from|" +
            "drop\\s+|create\\s+|alter\\s+|truncate\\s+|" +
            "union\\s+select|union\\s+all\\s+select|" +
            "into\\s+outfile|into\\s+dumpfile|load_file|" +
            "benchmark\\s*\\(|sleep\\s*\\(|waitfor\\s+delay)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DANGEROUS_CHARS = Pattern.compile("(\\x00|\\x1a)");
    
    private static final int MAX_LENGTH = 4000;
    private static final int MAX_DEPTH = 10;

    public String validateAndSanitize(String cqlFilter) {
        if (cqlFilter == null || cqlFilter.trim().isEmpty()) {
            return null;
        }

        String trimmed = cqlFilter.trim();

        if (trimmed.length() > MAX_LENGTH) {
            log.warn("[CqlFilterValidator] CQL too long: {} chars", trimmed.length());
            throw new ServiceException(CQL_FILTER_TOO_LONG);
        }

        if (INJECTION_PATTERN.matcher(trimmed).find()) {
            log.warn("[CqlFilterValidator] Injection detected: {}", trimmed.substring(0, Math.min(100, trimmed.length())));
            throw new ServiceException(CQL_FILTER_INJECTION_DETECTED);
        }

        if (DANGEROUS_CHARS.matcher(trimmed).find()) {
            log.warn("[CqlFilterValidator] Dangerous chars in CQL");
            throw new ServiceException(CQL_FILTER_INVALID);
        }

        validateParentheses(trimmed);

        return trimmed;
    }

    private void validateParentheses(String cql) {
        int depth = 0;
        int maxDepth = 0;
        for (char c : cql.toCharArray()) {
            if (c == '(') {
                depth++;
                maxDepth = Math.max(maxDepth, depth);
            } else if (c == ')') {
                depth--;
            }
            if (depth < 0 || maxDepth > MAX_DEPTH) {
                throw new ServiceException(CQL_FILTER_INVALID);
            }
        }
        if (depth != 0) {
            throw new ServiceException(CQL_FILTER_INVALID);
        }
    }
}
