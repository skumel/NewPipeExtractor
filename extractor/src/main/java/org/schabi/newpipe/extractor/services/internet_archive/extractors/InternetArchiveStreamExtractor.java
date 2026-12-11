package org.schabi.newpipe.extractor.services.internet_archive.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveStreamLinkHandlerFactory;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.SubtitlesStream;
import org.schabi.newpipe.extractor.stream.VideoStream;
import org.schabi.newpipe.extractor.utils.LocaleCompat;
import org.schabi.newpipe.extractor.utils.Utils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class InternetArchiveStreamExtractor extends StreamExtractor {

    private static final Pattern SUBTITLE_LANG_PATTERN = Pattern.compile(
            "\\.([a-z]{2,3})(?:-[A-Za-z0-9]+)?\\.(?:vtt|srt)$",
            Pattern.CASE_INSENSITIVE);

    private JsonObject data;
    private JsonObject metadata;
    private String itemId;
    private String server;
    private String dir;

    public InternetArchiveStreamExtractor(final StreamingService service,
                                          final LinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        itemId = getId();
        final String apiUrl = InternetArchiveStreamLinkHandlerFactory.METADATA_API_ENDPOINT
                + itemId;
        final String body = downloader.get(apiUrl, getExtractorLocalization()).responseBody();
        try {
            data = JsonParser.object().from(body);
        } catch (final JsonParserException e) {
            throw new ExtractionException("Could not parse Internet Archive metadata JSON", e);
        }
        metadata = data.getObject("metadata");
        if (data.getBoolean("is_dark", false) || metadata == null || metadata.isEmpty()) {
            throw new ContentNotAvailableException(
                    "Internet Archive item is unavailable or dark: " + itemId);
        }
        server = data.getString("server");
        dir = data.getString("dir");
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        return InternetArchiveParsingHelper.getFirstString(metadata, "title", itemId);
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        return InternetArchiveParsingHelper.getFirstString(
                metadata, "publicdate",
                InternetArchiveParsingHelper.getFirstString(metadata, "date", ""));
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() {
        return InternetArchiveParsingHelper.parseDate(getTextualUploadDate());
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        return InternetArchiveParsingHelper.buildThumbnails(itemId);
    }

    @Nonnull
    @Override
    public Description getDescription() {
        final String desc = InternetArchiveParsingHelper.getFirstString(
                metadata, "description", "");
        return Description.of(desc, Description.Type.HTML);
    }

    @Override
    public long getLength() {
        final JsonArray files = data.getArray("files");
        long best = 0;
        if (files != null) {
            for (int i = 0; i < files.size(); i++) {
                final JsonObject file = files.getObject(i);
                final String name = file.getString("name", "").toLowerCase(Locale.ROOT);
                if (name.endsWith(".mp4") || name.endsWith(".webm")
                        || name.endsWith(".mp3") || name.endsWith(".m4a")) {
                    final long parsed = InternetArchiveParsingHelper.parseDurationSeconds(
                            file.getString("length"));
                    if (parsed > best) {
                        best = parsed;
                    }
                }
            }
        }
        if (best > 0) {
            return best;
        }
        return InternetArchiveParsingHelper.parseDurationSeconds(
                InternetArchiveParsingHelper.getFirstString(metadata, "runtime", ""));
    }

    @Nonnull
    @Override
    public String getUploaderName() {
        final String creator = InternetArchiveParsingHelper.getFirstString(
                metadata, "creator", "");
        if (!creator.isEmpty()) {
            return creator;
        }
        return InternetArchiveParsingHelper.getFirstString(
                metadata, "uploader", "Internet Archive");
    }

    @Nonnull
    @Override
    public String getUploaderUrl() {
        final List<String> collections = InternetArchiveParsingHelper.getStringList(
                metadata, "collection");
        if (!collections.isEmpty()) {
            return "https://archive.org/details/" + collections.get(0) + "?tab=collection";
        }
        return "";
    }

    @Nonnull
    @Override
    public List<String> getTags() {
        return InternetArchiveParsingHelper.getStringList(metadata, "subject");
    }

    @Override
    public List<VideoStream> getVideoStreams() {
        final JsonArray files = data.getArray("files");
        if (files == null) {
            return Collections.emptyList();
        }
        final List<VideoStream> streams = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            final String fileName = file.getString("name");
            if (Utils.isBlank(fileName)
                    || "Metadata".equalsIgnoreCase(file.getString("format"))) {
                continue;
            }
            final MediaFormat mediaFormat = resolveVideoFormat(fileName);
            if (mediaFormat == null) {
                continue;
            }
            final String streamUrl = InternetArchiveParsingHelper.buildFileUrl(
                    server, dir, itemId, fileName);
            final String height = file.getString("height");
            final String resolution;
            if (!Utils.isBlank(height)) {
                resolution = height.trim() + "p";
            } else {
                resolution = file.getString("format", mediaFormat.name);
            }
            streams.add(new VideoStream.Builder()
                    .setId(fileName)
                    .setContent(streamUrl, true)
                    .setIsVideoOnly(false)
                    .setMediaFormat(mediaFormat)
                    .setResolution(resolution)
                    .build());
        }
        return streams;
    }

    @Override
    public List<VideoStream> getVideoOnlyStreams() {
        return Collections.emptyList();
    }

    @Override
    public List<AudioStream> getAudioStreams() {
        final JsonArray files = data.getArray("files");
        if (files == null) {
            return Collections.emptyList();
        }
        final List<AudioStream> streams = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            final String fileName = file.getString("name");
            if (Utils.isBlank(fileName)) {
                continue;
            }
            final MediaFormat mediaFormat = resolveAudioFormat(fileName);
            if (mediaFormat == null) {
                continue;
            }
            final String streamUrl = InternetArchiveParsingHelper.buildFileUrl(
                    server, dir, itemId, fileName);
            streams.add(new AudioStream.Builder()
                    .setId(fileName)
                    .setContent(streamUrl, true)
                    .setMediaFormat(mediaFormat)
                    .setAverageBitrate(AudioStream.UNKNOWN_BITRATE)
                    .build());
        }
        return streams;
    }

    @Nonnull
    @Override
    public List<SubtitlesStream> getSubtitlesDefault() {
        final JsonArray files = data.getArray("files");
        if (files == null) {
            return Collections.emptyList();
        }
        final List<SubtitlesStream> subtitles = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            final String fileName = file.getString("name");
            if (Utils.isBlank(fileName)) {
                continue;
            }
            final String lower = fileName.toLowerCase(Locale.ROOT);
            final MediaFormat format;
            if (lower.endsWith(".vtt")) {
                format = MediaFormat.VTT;
            } else if (lower.endsWith(".srt")) {
                format = MediaFormat.SRT;
            } else {
                continue;
            }
            final String subUrl = InternetArchiveParsingHelper.buildFileUrl(
                    server, dir, itemId, fileName);
            final String langCode = extractSubtitleLang(fileName);
            try {
                subtitles.add(new SubtitlesStream.Builder()
                        .setId(fileName)
                        .setContent(subUrl, true)
                        .setMediaFormat(format)
                        .setLanguageCode(langCode)
                        .setAutoGenerated(false)
                        .build());
            } catch (final ParsingException ignored) {
            }
        }
        return subtitles;
    }

    @Nonnull
    @Override
    public List<SubtitlesStream> getSubtitles(final MediaFormat format) {
        final List<SubtitlesStream> all = getSubtitlesDefault();
        final List<SubtitlesStream> filtered = new ArrayList<>();
        for (final SubtitlesStream stream : all) {
            if (stream.getFormat() == format) {
                filtered.add(stream);
            }
        }
        return filtered;
    }

    @Override
    public StreamType getStreamType() {
        final String mediaType = InternetArchiveParsingHelper.getFirstString(
                metadata, "mediatype", "");
        if ("audio".equalsIgnoreCase(mediaType)
                || (getVideoStreams().isEmpty() && !getAudioStreams().isEmpty())) {
            return StreamType.AUDIO_STREAM;
        }
        return StreamType.VIDEO_STREAM;
    }

    @Nullable
    private static MediaFormat resolveVideoFormat(@Nonnull final String fileName) {
        final String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".mp4")) {
            return MediaFormat.MPEG_4;
        }
        if (lower.endsWith(".webm")) {
            return MediaFormat.WEBM;
        }
        if (lower.endsWith(".3gp")) {
            return MediaFormat.v3GPP;
        }
        return null;
    }

    @Nullable
    private static MediaFormat resolveAudioFormat(@Nonnull final String fileName) {
        final String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".mp3")) {
            return MediaFormat.MP3;
        }
        if (lower.endsWith(".m4a")) {
            return MediaFormat.M4A;
        }
        if (lower.endsWith(".ogg")) {
            return MediaFormat.OGG;
        }
        if (lower.endsWith(".opus")) {
            return MediaFormat.OPUS;
        }
        if (lower.endsWith(".flac")) {
            return MediaFormat.FLAC;
        }
        if (lower.endsWith(".wav")) {
            return MediaFormat.WAV;
        }
        return null;
    }

    @Nonnull
    private static String extractSubtitleLang(@Nonnull final String fileName) {
        final Matcher matcher = SUBTITLE_LANG_PATTERN.matcher(fileName);
        if (matcher.find()) {
            final String tag = matcher.group(1);
            if (LocaleCompat.forLanguageTag(tag).isPresent()) {
                return tag;
            }
        }
        return "en";
    }
}
