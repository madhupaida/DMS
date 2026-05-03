package com.dms.i18n;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.LocaleResolver;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;

/**
 * Convenience service for resolving i18n messages.
 * Inject this wherever you need locale-aware error or response text.
 */
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageSource messageSource;
    private final LocaleResolver localeResolver;
    private final HttpServletRequest httpServletRequest;

    public String get(String key, Object... args) {
        Locale locale = localeResolver.resolveLocale(httpServletRequest);
        return messageSource.getMessage(key, args, key, locale);
    }

    public String get(String key, Locale locale, Object... args) {
        return messageSource.getMessage(key, args, key, locale);
    }
}
