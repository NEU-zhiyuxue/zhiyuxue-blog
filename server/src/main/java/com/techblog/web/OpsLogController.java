package com.techblog.web;

import com.techblog.service.OpsLogService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

@RestController
@RequestMapping("/api/ops/logs")
public class OpsLogController {
    private final OpsLogService logs;

    public OpsLogController(OpsLogService logs) {
        this.logs = logs;
    }

    @GetMapping
    public Mono<Map<String, Object>> list(
            @RequestHeader(value = "X-Log-Key", required = false) String key
    ) {
        return Mono.fromCallable(() -> {
            logs.requireKey(key);
            return logs.list();
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping(value = "/{name}", produces = MediaType.TEXT_PLAIN_VALUE)
    public Mono<String> read(
            @RequestHeader(value = "X-Log-Key", required = false) String key,
            @PathVariable String name,
            @RequestParam(value = "tail", required = false) Integer tail
    ) {
        return Mono.fromCallable(() -> {
            logs.requireKey(key);
            return logs.read(name, tail);
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
