package com.tatu.traceability.version;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/version")
public class VersionController {
    private final String version;
    private final String revision;

    public VersionController(
            @Value("${app.version}") String version,
            @Value("${app.revision}") String revision) {
        this.version = version;
        this.revision = revision;
    }

    @GetMapping
    public VersionResponse getVersion() {
        return new VersionResponse(version, revision);
    }

    public record VersionResponse(String version, String revision) {
    }
}
