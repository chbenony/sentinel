package dev.sentinel;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.nio.file.Path;

public class PolicyLoader {
    private final Path filePath;
    private final YAMLMapper yamlMapper;

    public PolicyLoader(Path filePath, YAMLMapper yamlMapper) {
        this.filePath = filePath;
        this.yamlMapper = yamlMapper;
    }

    public PolicyConfig load() {
        return yamlMapper.readValue(filePath, PolicyConfig.class);
    }

    public static YAMLMapper defaultYamlMapper() {
        return YAMLMapper.builder()
                .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .build();
    }
}
