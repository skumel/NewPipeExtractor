package org.schabi.newpipe.extractor.services.internet_archive.extractors.infoItems;

import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveParsingHelper;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class InternetArchiveStreamInfoItemExtractor implements StreamInfoItemExtractor {

    private final JsonObject doc;
    private final String identifier;

    public InternetArchiveStreamInfoItemExtractor(@Nonnull final JsonObject doc) {
        this.doc = doc;
        this.identifier = doc.getString("identifier", "");
    }

    @Override
    public StreamType getStreamType() {
        final String mediaType = doc.getString("mediatype", "");
        if ("audio".equalsIgnoreCase(mediaType)) {
            return StreamType.AUDIO_STREAM;
        }
        return StreamType.VIDEO_STREAM;
    }

    @Override
    public boolean isAd() {
        return false;
    }

    @Override
    public long getDuration() {
        return -1;
    }

    @Override
    public long getViewCount() {
        return doc.getLong("downloads", -1);
    }

    @Override
    public String getUploaderName() {
        return InternetArchiveParsingHelper.getFirstString(doc, "creator", "Internet Archive");
    }

    @Override
    public String getUploaderUrl() {
        return "";
    }

    @Override
    public boolean isUploaderVerified() {
        return false;
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        return doc.getString("publicdate");
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() throws ParsingException {
        return InternetArchiveParsingHelper.parseDate(getTextualUploadDate());
    }

    @Override
    public String getName() throws ParsingException {
        return InternetArchiveParsingHelper.getFirstString(doc, "title", identifier);
    }

    @Override
    public String getUrl() throws ParsingException {
        return "https://archive.org/details/" + identifier;
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        return InternetArchiveParsingHelper.buildThumbnails(identifier);
    }
}
