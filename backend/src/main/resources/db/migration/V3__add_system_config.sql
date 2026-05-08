CREATE TABLE IF NOT EXISTS system_config (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value VARCHAR(2000)
);

-- Initiale Dummy-Werte setzen, damit nicht leer.
INSERT INTO system_config (config_key, config_value) VALUES ('OPENROUTER_API_KEY', '') ON CONFLICT DO NOTHING;
INSERT INTO system_config (config_key, config_value) VALUES ('OPENROUTER_MODEL', 'google/gemini-2.5-flash') ON CONFLICT DO NOTHING;
