package org.schabi.newpipe.extractor.services.jworg.extractors;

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
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.SubtitlesStream;
import org.schabi.newpipe.extractor.stream.VideoStream;
import org.schabi.newpipe.extractor.utils.Utils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class JwOrgStreamExtractor extends StreamExtractor {

    private JsonObject mediaObj;
    private String jwLang;

    public JwOrgStreamExtractor(final StreamingService service,
                                final LinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String[] parts = JwOrgParsingHelper.splitCompositeId(
                getId(), getExtractorLocalization());
        jwLang = parts[0];
        final String lank = parts[1];
        final String apiUrl = JwOrgParsingHelper.MEDIATOR_API_BASE
                + "media-items/" + jwLang + "/" + lank + "?clientType=www";
        final String body = downloader.get(apiUrl, getExtractorLocalization()).responseBody();
        try {
            final JsonObject root = JsonParser.object().from(body);
            final JsonArray mediaArray = root.getArray("media");
            if (mediaArray == null || mediaArray.isEmpty()) {
                throw new ContentNotAvailableException("JW.org media item not found: " + getId());
            }
            mediaObj = mediaArray.getObject(0);
        } catch (final JsonParserException e) {
            throw new ExtractionException("Could not parse JW.org media-items JSON", e);
        }
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        return mediaObj.getString("title", "");
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        return mediaObj.getString("firstPublished");
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() {
        return JwOrgParsingHelper.parseIsoDate(getTextualUploadDate());
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        return JwOrgParsingHelper.extractImages(mediaObj.getObject("images"));
    }

    @Nonnull
    @Override
    public Description getDescription() {
        return Description.of(mediaObj.getString("description"), Description.Type.PLAIN_TEXT);
    }

    @Override
    public long getLength() {
        return Math.round(mediaObj.getDouble("duration", 0));
    }

    @Nonnull
    @Override
    public String getUploaderName() {
        return "JW.org";
    }

    @Nonnull
    @Override
    public String getUploaderUrl() {
        final String locale = JwOrgParsingHelper.toWebLocale(jwLang);
        final String primaryCategory = mediaObj.getString("primaryCategory");
        if (!Utils.isBlank(primaryCategory)) {
            return "https://www.jw.org/" + locale + "/library/videos/#"
                    + locale + "/categories/" + primaryCategory;
        }
        return "https://www.jw.org/" + locale + "/library/videos/#" + locale + "/home";
    }

    @Nonnull
    @Override
    public List<String> getTags() {
        final JsonArray tags = mediaObj.getArray("tags");
        if (tags == null) {
            return Collections.emptyList();
        }
        final List<String> result = new ArrayList<>();
        for (int i = 0; i < tags.size(); i++) {
            final String tag = tags.getString(i);
            if (!Utils.isBlank(tag) && !"JWORGExclude".equals(tag)) {
                result.add(tag);
            }
        }
        return result;
    }

    @Override
    public List<VideoStream> getVideoStreams() {
        final JsonArray files = mediaObj.getArray("files");
        if (files == null) {
            return Collections.emptyList();
        }
        final Set<String> unburnedLabels = new LinkedHashSet<>();
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            if (!file.getBoolean("subtitled", false)) {
                final String label = file.getString("label", "");
                if (!label.isEmpty()) {
                    unburnedLabels.add(label);
                }
            }
        }

        final List<VideoStream> streams = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            final String mime = file.getString("mimetype", "").toLowerCase(Locale.ROOT);
            final MediaFormat format = resolveVideoFormat(mime);
            final String url = file.getString("progressiveDownloadURL");
            if (format == null || Utils.isBlank(url)) {
                continue;
            }
            final String label = file.getString("label", "");
            final boolean subtitled = file.getBoolean("subtitled", false);
            if (subtitled && unburnedLabels.contains(label)) {
                continue;
            }
            final String id = subtitled ? label + "-sub" : label;
            streams.add(new VideoStream.Builder()
                    .setId(!id.isEmpty() ? id : String.valueOf(i))
                    .setContent(url, true)
                    .setIsVideoOnly(false)
                    .setMediaFormat(format)
                    .setResolution(!label.isEmpty() ? label : VideoStream.RESOLUTION_UNKNOWN)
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
        final JsonArray files = mediaObj.getArray("files");
        if (files == null) {
            return Collections.emptyList();
        }
        final List<AudioStream> streams = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            final String mime = file.getString("mimetype", "").toLowerCase(Locale.ROOT);
            final String url = file.getString("progressiveDownloadURL");
            if (!mime.startsWith("audio/") || Utils.isBlank(url)) {
                continue;
            }
            final MediaFormat format = mime.contains("mpeg")
                    ? MediaFormat.MP3
                    : mime.contains("mp4") ? MediaFormat.M4A : null;
            final int bitrate = (int) Math.round(file.getDouble("bitRate", -1));
            streams.add(new AudioStream.Builder()
                    .setId(file.getString("label", String.valueOf(i)))
                    .setContent(url, true)
                    .setMediaFormat(format)
                    .setAverageBitrate(bitrate > 0 ? bitrate : AudioStream.UNKNOWN_BITRATE)
                    .build());
        }
        return streams;
    }

    @Nonnull
    @Override
    public List<SubtitlesStream> getSubtitlesDefault() {
        final JsonArray files = mediaObj.getArray("files");
        if (files == null) {
            return Collections.emptyList();
        }
        final List<SubtitlesStream> subtitles = new ArrayList<>();
        final Set<String> seenUrls = new LinkedHashSet<>();
        final String langTag = JwOrgParsingHelper.toWebLocale(jwLang);
        for (int i = 0; i < files.size(); i++) {
            final JsonObject file = files.getObject(i);
            final JsonObject subObj = file.getObject("subtitles");
            if (subObj == null) {
                continue;
            }
            final String subUrl = subObj.getString("url");
            if (Utils.isBlank(subUrl) || !seenUrls.add(subUrl)) {
                continue;
            }
            try {
                subtitles.add(new SubtitlesStream.Builder()
                        .setId(langTag + ".vtt")
                        .setContent(subUrl, true)
                        .setMediaFormat(MediaFormat.VTT)
                        .setLanguageCode(langTag)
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
        if (format == MediaFormat.VTT) {
            return getSubtitlesDefault();
        }
        return Collections.emptyList();
    }

    @Override
    public StreamType getStreamType() {
        if ("audio".equalsIgnoreCase(mediaObj.getString("type"))) {
            return StreamType.AUDIO_STREAM;
        }
        return StreamType.VIDEO_STREAM;
    }

    @Nullable
    private static MediaFormat resolveVideoFormat(@Nonnull final String mime) {
        if (mime.contains("mp4")) {
            return MediaFormat.MPEG_4;
        }
        if (mime.contains("3gpp")) {
            return MediaFormat.v3GPP;
        }
        if (mime.contains("webm")) {
            return MediaFormat.WEBM;
        }
        return null;
    }
}
