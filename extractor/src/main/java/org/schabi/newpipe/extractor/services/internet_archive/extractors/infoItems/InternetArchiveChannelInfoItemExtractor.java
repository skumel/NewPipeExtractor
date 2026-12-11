package org.schabi.newpipe.extractor.services.internet_archive.extractors.infoItems;

import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveParsingHelper;

import java.util.List;

import javax.annotation.Nonnull;

public class InternetArchiveChannelInfoItemExtractor implements ChannelInfoItemExtractor {

    private final JsonObject doc;
    private final String identifier;

    public InternetArchiveChannelInfoItemExtractor(@Nonnull final JsonObject doc) {
        this.doc = doc;
        this.identifier = doc.getString("identifier", "");
    }

    @Override
    public String getDescription() {
        return InternetArchiveParsingHelper.getFirstString(doc, "description", "");
    }

    @Override
    public long getSubscriberCount() {
        return -1;
    }

    @Override
    public long getStreamCount() {
        return -1;
    }

    @Override
    public boolean isVerified() {
        return false;
    }

    @Override
    public String getName() throws ParsingException {
        return InternetArchiveParsingHelper.getFirstString(doc, "title", identifier);
    }

    @Override
    public String getUrl() throws ParsingException {
        return "https://archive.org/details/" + identifier + "?tab=collection";
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        return InternetArchiveParsingHelper.buildThumbnails(identifier);
    }
}
