package org.schabi.newpipe.extractor.services.jworg.extractors;

import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.localization.Localization;
import org.schabi.newpipe.extractor.utils.Utils;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public final class JwOrgParsingHelper {

    public static final String MEDIATOR_API_BASE = "https://b.jw-cdn.org/apis/mediator/v1/";
    public static final String SEARCH_API_BASE = "https://b.jw-cdn.org/apis/search";
    public static final String JWT_URL = "https://b.jw-cdn.org/tokens/jworg.jwt";
    public static final String DEFAULT_JW_LANG = "E";

    private static final Map<String, String> LOCALE_TO_JW = Map.ofEntries(
            Map.entry("en", "E"),
            Map.entry("es", "S"),
            Map.entry("fr", "F"),
            Map.entry("de", "X"),
            Map.entry("pt", "T"),
            Map.entry("it", "I"),
            Map.entry("ja", "J"),
            Map.entry("ko", "KO"),
            Map.entry("ru", "U"),
            Map.entry("zh", "CHS"),
            Map.entry("ar", "A"),
            Map.entry("hi", "HI"),
            Map.entry("pl", "P"),
            Map.entry("tr", "TK"),
            Map.entry("nl", "O"),
            Map.entry("sv", "Z"),
            Map.entry("uk", "K"),
            Map.entry("ro", "M"),
            Map.entry("vi", "VT"),
            Map.entry("id", "IN"),
            Map.entry("tl", "TG")
    );

    private static final Map<String, String> JW_TO_LOCALE = Map.ofEntries(
            Map.entry("E", "en"),
            Map.entry("S", "es"),
            Map.entry("F", "fr"),
            Map.entry("X", "de"),
            Map.entry("T", "pt"),
            Map.entry("I", "it"),
            Map.entry("J", "ja"),
            Map.entry("KO", "ko"),
            Map.entry("U", "ru"),
            Map.entry("CHS", "zh"),
            Map.entry("A", "ar"),
            Map.entry("HI", "hi"),
            Map.entry("P", "pl"),
            Map.entry("TK", "tr"),
            Map.entry("O", "nl"),
            Map.entry("Z", "sv"),
            Map.entry("K", "uk"),
            Map.entry("M", "ro"),
            Map.entry("VT", "vi"),
            Map.entry("IN", "id"),
            Map.entry("TG", "tl")
    );

    private static volatile String cachedJwt;

    private JwOrgParsingHelper() {
    }

    @Nonnull
    public static String toJwLangCode(@Nullable final Localization localization,
                                      @Nullable final String explicitCodeOrLocale) {
        if (!Utils.isBlank(explicitCodeOrLocale)) {
            final String trimmed = explicitCodeOrLocale.trim();
            final String upper = trimmed.toUpperCase(Locale.ROOT);
            if (JW_TO_LOCALE.containsKey(upper)) {
                return upper;
            }
            final String lower = trimmed.toLowerCase(Locale.ROOT);
            if (LOCALE_TO_JW.containsKey(lower)) {
                return LOCALE_TO_JW.get(lower);
            }
            if (trimmed.equals(upper) && trimmed.length() <= 4) {
                return trimmed;
            }
        }
        if (localization != null && !Utils.isBlank(localization.getLanguageCode())) {
            final String mapped = LOCALE_TO_JW.get(
                    localization.getLanguageCode().toLowerCase(Locale.ROOT));
            if (mapped != null) {
                return mapped;
            }
        }
        return DEFAULT_JW_LANG;
    }

    @Nonnull
    public static String toWebLocale(@Nullable final String jwLangCode) {
        if (Utils.isBlank(jwLangCode)) {
            return "en";
        }
        final String mapped = JW_TO_LOCALE.get(jwLangCode.trim().toUpperCase(Locale.ROOT));
        return mapped != null ? mapped : "en";
    }

    @Nonnull
    public static String[] splitCompositeId(@Nonnull final String id,
                                            @Nullable final Localization localization) {
        final int idx = id.indexOf(':');
        if (idx > 0 && idx < id.length() - 1) {
            return new String[]{id.substring(0, idx), id.substring(idx + 1)};
        }
        return new String[]{toJwLangCode(localization, null), id};
    }

    @Nonnull
    public static List<Image> extractImages(@Nullable final JsonObject imagesObj) {
        if (imagesObj == null || imagesObj.isEmpty()) {
            return List.of();
        }
        final List<Image> images = new ArrayList<>();
        final Set<String> seenUrls = new LinkedHashSet<>();
        final String[] variants = {"wss", "lsr", "lss", "pnr", "sqr"};
        for (final String variant : variants) {
            final JsonObject variantObj = imagesObj.getObject(variant);
            if (variantObj == null) {
                continue;
            }
            addImageIfPresent(images, seenUrls, variantObj.getString("xl"),
                    Image.ResolutionLevel.HIGH);
            addImageIfPresent(images, seenUrls, variantObj.getString("lg"),
                    Image.ResolutionLevel.MEDIUM);
            addImageIfPresent(images, seenUrls, variantObj.getString("md"),
                    Image.ResolutionLevel.MEDIUM);
            addImageIfPresent(images, seenUrls, variantObj.getString("sm"),
                    Image.ResolutionLevel.LOW);
        }
        return images;
    }

    private static void addImageIfPresent(@Nonnull final List<Image> images,
                                          @Nonnull final Set<String> seenUrls,
                                          @Nullable final String url,
                                          @Nonnull final Image.ResolutionLevel level) {
        if (!Utils.isBlank(url) && seenUrls.add(url)) {
            images.add(new Image(url, Image.HEIGHT_UNKNOWN, Image.WIDTH_UNKNOWN, level));
        }
    }

    @Nullable
    public static DateWrapper parseIsoDate(@Nullable final String raw) {
        if (Utils.isBlank(raw)) {
            return null;
        }
        try {
            return new DateWrapper(Instant.parse(raw.trim()));
        } catch (final DateTimeParseException ignored) {
            return null;
        }
    }

    public static long parseDurationLabel(@Nullable final String raw) {
        if (Utils.isBlank(raw)) {
            return -1;
        }
        final String[] parts = raw.trim().split(":");
        long total = 0;
        try {
            for (final String part : parts) {
                total = total * 60 + Long.parseLong(part.trim());
            }
            return total;
        } catch (final NumberFormatException ignored) {
            return -1;
        }
    }

    @Nonnull
    public static String fetchSearchJwt(@Nonnull final Downloader downloader)
            throws IOException, ReCaptchaException {
        if (!Utils.isBlank(cachedJwt)) {
            return cachedJwt;
        }
        final String token = downloader.get(JWT_URL).responseBody().trim();
        cachedJwt = token;
        return token;
    }

    public static void clearCachedJwt() {
        cachedJwt = null;
    }
}
