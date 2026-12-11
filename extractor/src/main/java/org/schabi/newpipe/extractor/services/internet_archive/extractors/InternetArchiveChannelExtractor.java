package org.schabi.newpipe.extractor.services.internet_archive.extractors;

import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.ReadyChannelTabListLinkHandler;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveChannelLinkHandlerFactory;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;

public class InternetArchiveChannelExtractor extends ChannelExtractor {

    private JsonObject metadata;
    private String rawIdentifier;

    public InternetArchiveChannelExtractor(final StreamingService service,
                                           final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String id = getId();
        if (id.startsWith("@")) {
            rawIdentifier = id;
            metadata = new JsonObject();
            return;
        }
        rawIdentifier = id.startsWith(InternetArchiveChannelLinkHandlerFactory.COLLECTION_PREFIX)
                ? id.substring(InternetArchiveChannelLinkHandlerFactory.COLLECTION_PREFIX.length())
                : id;
        final String body = downloader.get(
                "https://archive.org/metadata/" + rawIdentifier,
                getExtractorLocalization()).responseBody();
        try {
            final JsonObject root = JsonParser.object().from(body);
            metadata = root.getObject("metadata", new JsonObject());
        } catch (final JsonParserException e) {
            throw new ExtractionException(
                    "Could not parse Internet Archive collection metadata", e);
        }
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        return InternetArchiveParsingHelper.getFirstString(metadata, "title", rawIdentifier);
    }

    @Nonnull
    @Override
    public List<Image> getAvatars() {
        if (rawIdentifier.startsWith("@")) {
            return Collections.emptyList();
        }
        return InternetArchiveParsingHelper.buildThumbnails(rawIdentifier);
    }

    @Nonnull
    @Override
    public List<Image> getBanners() {
        return Collections.emptyList();
    }

    @Override
    public String getFeedUrl() {
        return null;
    }

    @Override
    public long getSubscriberCount() {
        return -1;
    }

    @Override
    public String getDescription() {
        return InternetArchiveParsingHelper.getFirstString(metadata, "description", "");
    }

    @Override
    public String getParentChannelName() {
        return "";
    }

    @Override
    public String getParentChannelUrl() {
        return "";
    }

    @Nonnull
    @Override
    public List<Image> getParentChannelAvatars() {
        return Collections.emptyList();
    }

    @Override
    public boolean isVerified() {
        return false;
    }

    @Nonnull
    @Override
    public List<ListLinkHandler> getTabs() throws ParsingException {
        return List.of(new ReadyChannelTabListLinkHandler(
                getUrl(),
                getId(),
                ChannelTabs.VIDEOS,
                InternetArchiveChannelTabExtractor::new));
    }
}
