package com.kyc.adapters;

import com.kyc.ports.MailPort;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "kyc.mail", name = "mode", havingValue = "log", matchIfMissing = true)
public class LoggingMailAdapter implements MailPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingMailAdapter.class);

    private final Map<String, String> lastUrls = new ConcurrentHashMap<>();
    private final Map<String, String> lastByTemplate = new ConcurrentHashMap<>();
    private final Map<String, String> lastCodes = new ConcurrentHashMap<>();
    private final Map<String, String> lastCodesByTemplate = new ConcurrentHashMap<>();

    @Override
    public void send(String to, String correlationId, String template, String url) {
        send(to, correlationId, template, url, Map.of());
    }

    @Override
    public void send(String to, String correlationId, String template, String url, Map<String, String> extras) {
        lastUrls.put(correlationId, url);
        lastByTemplate.put(template, url);
        String code = extras == null ? null : extras.get("code");
        if (code != null && !code.isBlank()) {
            lastCodes.put(correlationId, code);
            lastCodesByTemplate.put(template, code);
            log.info("mail to={} correlation_id={} template={} url={} code={}", to, correlationId, template, url, code);
            return;
        }
        log.info("mail to={} correlation_id={} template={} url={}", to, correlationId, template, url);
    }

    @Override
    public Optional<String> lastUrl(String correlationId) {
        return Optional.ofNullable(lastUrls.get(correlationId));
    }

    @Override
    public Optional<String> lastUrlForTemplate(String template) {
        return Optional.ofNullable(lastByTemplate.get(template));
    }

    @Override
    public Optional<String> lastCode(String correlationId) {
        return Optional.ofNullable(lastCodes.get(correlationId));
    }

    @Override
    public Optional<String> lastCodeForTemplate(String template) {
        return Optional.ofNullable(lastCodesByTemplate.get(template));
    }
}
