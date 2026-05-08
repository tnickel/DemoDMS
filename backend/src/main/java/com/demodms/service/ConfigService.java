package com.demodms.service;

import com.demodms.model.SystemConfig;
import com.demodms.repository.SystemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConfigService {

    private final SystemConfigRepository configRepository;

    public String getConfig(String key, String defaultValue) {
        return configRepository.findById(key)
            .map(SystemConfig::getValue)
            .orElse(defaultValue);
    }

    @Transactional
    public void setConfig(String key, String value) {
        SystemConfig config = configRepository.findById(key)
            .orElse(new SystemConfig(key, value));
        config.setValue(value);
        configRepository.save(config);
    }
}
