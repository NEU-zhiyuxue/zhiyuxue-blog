package com.techblog.service;

import com.techblog.config.BlogProperties;
import com.techblog.web.ApiException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class OpsLogService {
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final int DEFAULT_TAIL = 1000;
    private static final int MAX_TAIL = 5000;

    private final BlogProperties props;

    public OpsLogService(BlogProperties props) {
        this.props = props;
    }

    public void requireKey(String provided) {
        String expected = props.logApiKey() == null ? "" : props.logApiKey().trim();
        if (expected.isEmpty()) {
            throw new ApiException(503, "LOG_KEY_MISSING", "日志接口未配置密钥");
        }
        String actual = provided == null ? "" : provided.trim();
        byte[] left = expected.getBytes(StandardCharsets.UTF_8);
        byte[] right = actual.getBytes(StandardCharsets.UTF_8);
        if (left.length != right.length || !MessageDigest.isEqual(left, right)) {
            throw ApiException.unauthorized("日志密钥无效");
        }
    }

    public Map<String, Object> list() {
        Path dir = logDir();
        List<Map<String, Object>> files = new ArrayList<>();
        if (Files.isDirectory(dir)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path path : stream) {
                    if (!Files.isRegularFile(path)) continue;
                    String name = path.getFileName().toString();
                    if (!SAFE_NAME.matcher(name).matches()) continue;
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", name);
                    item.put("size", Files.size(path));
                    item.put("modifiedAt", Instant.ofEpochMilli(Files.getLastModifiedTime(path).toMillis()).toString());
                    files.add(item);
                }
            } catch (IOException e) {
                throw new ApiException(500, "LOG_READ_FAILED", "无法列出日志");
            }
        }
        files.sort(Comparator.comparing(item -> String.valueOf(item.get("name"))));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("dir", dir.toString());
        out.put("files", files);
        return out;
    }

    public String read(String name, Integer tail) {
        String fileName = (name == null || name.isBlank()) ? "app.log" : name.trim();
        if (!SAFE_NAME.matcher(fileName).matches()) {
            throw ApiException.badRequest("日志文件名无效");
        }
        Path dir = logDir();
        Path file = dir.resolve(fileName).normalize();
        if (!file.startsWith(dir)) {
            throw ApiException.badRequest("日志文件名无效");
        }
        if (!Files.isRegularFile(file)) {
            throw ApiException.notFound("日志不存在");
        }
        int lines = tail == null ? DEFAULT_TAIL : tail;
        if (lines < 1) lines = 1;
        if (lines > MAX_TAIL) lines = MAX_TAIL;
        try {
            List<String> all = Files.readAllLines(file, StandardCharsets.UTF_8);
            int from = Math.max(0, all.size() - lines);
            return String.join("\n", all.subList(from, all.size()));
        } catch (IOException e) {
            throw new ApiException(500, "LOG_READ_FAILED", "无法读取日志");
        }
    }

    private Path logDir() {
        String raw = props.logDir() == null || props.logDir().isBlank() ? "./logs" : props.logDir().trim();
        return Path.of(raw).toAbsolutePath().normalize();
    }
}
