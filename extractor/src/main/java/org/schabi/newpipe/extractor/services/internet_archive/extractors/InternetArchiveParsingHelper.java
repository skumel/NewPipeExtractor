package org.schabi.newpipe.extractor.services.internet_archive.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.utils.Utils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public final class InternetArchiveParsingHelper {

    public static final int DEFAULT_PAGE_SIZE = 30;
    private static final DateTimeFormatter SPACE_DATE_TIME
            = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private InternetArchiveParsingHelper() {
    }

    @Nonnull
    public static String buildAdvancedSearchUrl(@Nonnull final String luceneQuery,
                                                @Nonnull final String sort,
                                                final int page) {
        return "https://archive.org/advancedsearch.php?q="
                + Utils.encodeUrlUtf8(luceneQuery)
                + "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=downloads"
                + "&fl[]=publicdate&fl[]=mediatype&fl[]=description"
                + "&sort[]=" + Utils.encodeUrlUtf8(sort)
                + "&rows=" + DEFAULT_PAGE_SIZE
                + "&page=" + Math.max(1, page)
                + "&output=json";
    }

    @Nonnull
    public static String getFirstString(@Nullable final JsonObject obj,
                                        @Nonnull final String key,
                                        @Nonnull final String fallback) {
        if (obj == null || !obj.containsKey(key)) {
            return fallback;
        }
        final Object value = obj.get(key);
        if (value instanceof String) {
            final String text = ((String) value).trim();
            return text.isEmpty() ? fallback : text;
        }
        if (value instanceof JsonArray) {
            final JsonArray array = (JsonArray) value;
            for (int i = 0; i < array.size(); i++) {
                final String item = array.getString(i);
                if (!Utils.isBlank(item)) {
                    return item.trim();
                }
            }
        }
        return fallback;
    }

    @Nonnull
    public static List<String> getStringList(@Nullable final JsonObject obj,
                                             @Nonnull final String key) {
        if (obj == null || !obj.containsKey(key)) {
            return Collections.emptyList();
        }
        final Object value = obj.get(key);
        final List<String> result = new ArrayList<>();
        if (value instanceof String) {
            final String raw = (String) value;
            for (final String part : raw.split(";")) {
                final String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
        } else if (value instanceof JsonArray) {
            final JsonArray array = (JsonArray) value;
            for (int i = 0; i < array.size(); i++) {
                final String item = array.getString(i);
                if (!Utils.isBlank(item)) {
                    result.add(item.trim());
                }
            }
        }
        return result;
    }

    public static long parseDurationSeconds(@Nullable final String raw) {
        if (Utils.isBlank(raw)) {
            return 0;
        }
        final String trimmed = raw.trim();
        if (trimmed.contains(":")) {
            final String[] parts = trimmed.split(":");
            long total = 0;
            try {
                for (final String part : parts) {
                    total = total * 60 + Math.round(Double.parseDouble(part.trim()));
                }
                return Math.max(0, total);
            } catch (final NumberFormatException ignored) {
                return 0;
            }
        }
        try {
            return Math.max(0, Math.round(Double.parseDouble(trimmed)));
        } catch (final NumberFormatException ignored) {
            return 0;
        }
    }

    @Nullable
    public static DateWrapper parseDate(@Nullable final String raw) {
        if (Utils.isBlank(raw)) {
            return null;
        }
        final String trimmed = raw.trim();
        try {
            return new DateWrapper(OffsetDateTime.parse(trimmed));
        } catch (final DateTimeParseException ignored) {
        }
        try {
            return new DateWrapper(Instant.parse(trimmed));
        } catch (final DateTimeParseException ignored) {
        }
        try {
            final LocalDateTime ldt = LocalDateTime.parse(trimmed, SPACE_DATE_TIME);
            return new DateWrapper(ldt.atOffset(ZoneOffset.UTC));
        } catch (final DateTimeParseException ignored) {
        }
        try {
            final LocalDate date = LocalDate.parse(trimmed);
            return new DateWrapper(date.atStartOfDay().atOffset(ZoneOffset.UTC), true);
        } catch (final DateTimeParseException ignored) {
        }
        return null;
    }

    @Nonnull
    public static String buildFileUrl(@Nullable final String server,
                                      @Nullable final String dir,
                                      @Nonnull final String identifier,
                                      @Nonnull final String fileName) {
        final String[] segments = fileName.split("/");
        final StringBuilder encodedPath = new StringBuilder();
        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                encodedPath.append('/');
            }
            encodedPath.append(Utils.encodeUrlUtf8(segments[i]).replace("+", "%20"));
        }
        if (!Utils.isBlank(server) && !Utils.isBlank(dir)) {
            final String cleanDir = dir.endsWith("/")
                    ? dir.substring(0, dir.length() - 1)
                    : dir;
            return "https://" + server + cleanDir + "/" + encodedPath;
        }
        return "https://archive.org/download/" + identifier + "/" + encodedPath;
    }

    @Nonnull
    public static List<Image> buildThumbnails(@Nullable final String identifier) {
        if (Utils.isBlank(identifier)) {
            return Collections.emptyList();
        }
        return List.of(new Image(
                "https://archive.org/services/img/" + identifier,
                Image.HEIGHT_UNKNOWN,
                Image.WIDTH_UNKNOWN,
                Image.ResolutionLevel.MEDIUM));
    }

    public static int parsePageNumber(@Nonnull final String url) {
        try {
            final String pageParam = Utils.getQueryValue(Utils.stringToURL(url), "page");
            if (!Utils.isBlank(pageParam)) {
                return Math.max(1, Integer.parseInt(pageParam));
            }
        } catch (final Exception ignored) {
        }
        return 1;
    }

    @Nonnull
    public static String withPageNumber(@Nonnull final String url, final int nextPage) {
        if (url.contains("&page=")) {
            return url.replaceFirst("&page=\\d+", "&page=" + nextPage);
        }
        return url + "&page=" + nextPage;
    }
}
