package com.techblog.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class GeoService {
    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3}\\.){3}\\d{1,3}$");
    private static final Pattern IPV6 = Pattern.compile("^[0-9a-fA-F:]+$");
    private static final Duration TIMEOUT = Duration.ofSeconds(6);

    private final WebClient webClient = WebClient.builder()
            .codecs(c -> c.defaultCodecs().maxInMemorySize(256 * 1024))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final ConcurrentHashMap<String, Map<String, Object>> cache = new ConcurrentHashMap<>();

    public Mono<Map<String, Object>> lookup(String ip) {
        String value = ip == null ? "" : ip.trim();
        Map<String, Object> empty = base(value, "", "", "", "", "");
        if (value.isBlank() || (!IPV4.matcher(value).matches() && !IPV6.matcher(value).matches())) {
            return Mono.just(empty);
        }
        if (isPrivate(value)) {
            return Mono.just(base(value, "", "", "", "内网", "内网"));
        }
        Map<String, Object> hit = cache.get(value);
        if (hit != null) {
            return Mono.just(hit);
        }
        return lookupMir6(value)
                .flatMap(primary -> confirmForeign(value, primary))
                .switchIfEmpty(Mono.defer(() -> lookupIp9(value).flatMap(primary -> confirmForeign(value, primary))))
                .switchIfEmpty(Mono.defer(() -> lookupIpApi(value)))
                .defaultIfEmpty(empty)
                .map(result -> {
                    cache.put(value, result);
                    return result;
                })
                .onErrorReturn(empty);
    }

    /** Foreign results are checked against a second database when the country may be wrong. */
    private Mono<Map<String, Object>> confirmForeign(String ip, Map<String, Object> primary) {
        if (isChina(primary)) {
            return Mono.just(primary);
        }
        return lookupIpApi(ip)
                .map(secondary -> prefer(primary, secondary))
                .defaultIfEmpty(primary);
    }

    private static Map<String, Object> prefer(Map<String, Object> primary, Map<String, Object> secondary) {
        String c1 = textOf(primary, "country");
        String c2 = textOf(secondary, "country");
        if (!c1.isBlank() && !c2.isBlank() && !sameCountry(c1, c2)) {
            return secondary;
        }
        if (textOf(primary, "city").isBlank() && !textOf(secondary, "city").isBlank()) {
            return secondary;
        }
        return primary;
    }

    private Mono<Map<String, Object>> lookupMir6(String ip) {
        return webClient.get()
                .uri("https://api.mir6.com/api/ip?ip={ip}&type=json", ip)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(TIMEOUT)
                .flatMap(body -> {
                    try {
                        JsonNode root = mapper.readTree(body);
                        if (root.path("code").asInt() != 200) return Mono.empty();
                        JsonNode data = root.path("data");
                        if (!sameIp(ip, text(data, "ip"))) return Mono.empty();
                        String country = cleanArea(text(data, "country"));
                        String province = cleanArea(text(data, "province"));
                        String city = cleanArea(text(data, "city"));
                        String isp = shortIsp(text(data, "isp"));
                        if (province.isBlank() && city.isBlank() && country.isBlank()) return Mono.empty();
                        return Mono.just(base(ip, country, province, city, isp, label(country, province, city, isp)));
                    } catch (Exception e) {
                        return Mono.empty();
                    }
                })
                .onErrorResume(e -> Mono.empty());
    }

    private Mono<Map<String, Object>> lookupIp9(String ip) {
        return webClient.get()
                .uri("https://ip9.com.cn/get?ip={ip}", ip)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(TIMEOUT)
                .flatMap(body -> {
                    try {
                        JsonNode root = mapper.readTree(body);
                        if (root.path("ret").asInt() != 200) return Mono.empty();
                        JsonNode data = root.path("data");
                        if (!sameIp(ip, text(data, "ip"))) return Mono.empty();
                        String country = cleanArea(text(data, "country"));
                        String province = cleanArea(text(data, "prov"));
                        String city = cleanArea(text(data, "city"));
                        String isp = shortIsp(text(data, "isp"));
                        if (province.isBlank() && city.isBlank()) return Mono.empty();
                        return Mono.just(base(ip, country, province, city, isp, label(country, province, city, isp)));
                    } catch (Exception e) {
                        return Mono.empty();
                    }
                })
                .onErrorResume(e -> Mono.empty());
    }

    private Mono<Map<String, Object>> lookupIpApi(String ip) {
        return webClient.get()
                .uri("http://ip-api.com/json/{ip}?lang=zh-CN&fields=status,country,regionName,city,isp,query", ip)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(TIMEOUT)
                .flatMap(body -> {
                    try {
                        JsonNode root = mapper.readTree(body);
                        if (!"success".equals(root.path("status").asText())) return Mono.empty();
                        if (!sameIp(ip, text(root, "query"))) return Mono.empty();
                        String country = cleanArea(text(root, "country"));
                        String province = cleanArea(text(root, "regionName"));
                        String city = cleanArea(text(root, "city"));
                        String isp = shortIsp(text(root, "isp"));
                        if (province.isBlank() && city.isBlank()) return Mono.empty();
                        return Mono.just(base(ip, country, province, city, isp, label(country, province, city, isp)));
                    } catch (Exception e) {
                        return Mono.empty();
                    }
                })
                .onErrorResume(e -> Mono.empty());
    }

    private static Map<String, Object> base(String ip, String country, String region, String city, String isp, String label) {
        return Map.of(
                "ip", ip == null ? "" : ip,
                "country", country == null ? "" : country,
                "region", region == null ? "" : region,
                "city", city == null ? "" : city,
                "isp", isp == null ? "" : isp,
                "label", label == null ? "" : label
        );
    }

    private static String label(String country, String region, String city, String isp) {
        StringBuilder sb = new StringBuilder();
        append(sb, country);
        append(sb, region);
        if (!city.isBlank() && !city.equals(region)) append(sb, city);
        append(sb, isp);
        return sb.toString().trim();
    }

    private static void append(StringBuilder sb, String part) {
        if (part == null || part.isBlank()) return;
        if (sb.length() > 0) sb.append(' ');
        sb.append(part);
    }

    private static String cleanArea(String raw) {
        if (raw == null) return "";
        String s = raw.trim()
                .replace("省", "")
                .replace("市", "")
                .replace("自治区", "")
                .replace("特别行政区", "")
                .replace("壮族", "")
                .replace("回族", "")
                .replace("维吾尔", "");
        if (s.endsWith("地区")) s = s.substring(0, s.length() - 2);
        return s.trim();
    }

    private static String shortIsp(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String s = raw.trim();
        if (s.contains("电信") || s.equalsIgnoreCase("CHINANET") || s.toLowerCase().contains("telecom")) return "电信";
        if (s.contains("移动") || s.toLowerCase().contains("mobile")) return "移动";
        if (s.contains("联通") || s.toLowerCase().contains("unicom")) return "联通";
        if (s.contains("广电")) return "广电";
        if (s.contains("铁通")) return "铁通";
        return s.length() > 8 ? s.substring(0, 8) : s;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull() ? "" : v.asText("").trim();
    }

    private static String textOf(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    private static boolean sameIp(String expected, String actual) {
        if (actual == null || actual.isBlank()) return true;
        return expected.equalsIgnoreCase(actual.trim());
    }

    private static boolean isChina(Map<String, Object> result) {
        String country = textOf(result, "country");
        return country.equals("中国") || country.equalsIgnoreCase("CN") || country.equalsIgnoreCase("China");
    }

    private static boolean sameCountry(String a, String b) {
        return normalizeCountry(a).equals(normalizeCountry(b));
    }

    private static String normalizeCountry(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.equalsIgnoreCase("CN") || s.equalsIgnoreCase("China") || s.equals("中国")) return "中国";
        if (s.equalsIgnoreCase("US") || s.equalsIgnoreCase("USA") || s.equals("美国") || s.equals("美國")) return "美国";
        if (s.equalsIgnoreCase("BR") || s.equals("巴西")) return "巴西";
        return s;
    }

    private static boolean isPrivate(String ip) {
        if (ip.contains(":")) {
            String low = ip.toLowerCase();
            return low.equals("::1") || low.startsWith("fc") || low.startsWith("fd") || low.startsWith("fe80");
        }
        String[] p = ip.split("\\.");
        if (p.length != 4) return false;
        int a = Integer.parseInt(p[0]);
        int b = Integer.parseInt(p[1]);
        if (a == 10 || a == 127) return true;
        if (a == 192 && b == 168) return true;
        if (a == 172 && b >= 16 && b <= 31) return true;
        return a == 169 && b == 254;
    }
}
