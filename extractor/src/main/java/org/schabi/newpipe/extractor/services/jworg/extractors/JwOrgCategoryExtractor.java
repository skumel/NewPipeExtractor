package org.schabi.newpipe.extractor.services.jworg.extractors;

import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.ReadyChannelTabListLinkHandler;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;

public class JwOrgCategoryExtractor extends ChannelExtractor {

    private JsonObject categoryObj;
    private String jwLang;

    public JwOrgCategoryExtractor(final StreamingService service,
                                  final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    static JsonObject fetchCategoryData(@Nonnull final Downloader downloader,
                                        @Nonnull final String jwLang,
                                        @Nonnull final String categoryKey)
            throws IOException, ExtractionException {
        final String apiUrl = JwOrgParsingHelper.MEDIATOR_API_BASE
                + "categories/" + jwLang + "/" + categoryKey + "?detailed=1&clientType=www";
        final String body = downloader.get(apiUrl).responseBody();
        try {
            final JsonObject root = JsonParser.object().from(body);
            final JsonObject cat = root.getObject("category");
            if (cat == null) {
                throw new ContentNotAvailableException(
                        "JW.org category not found: " + categoryKey);
            }
            return cat;
        } catch (final JsonParserException e) {
            throw new ExtractionException("Could not parse JW.org category JSON", e);
        }
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String[] parts = JwOrgParsingHelper.splitCompositeId(
                getId(), getExtractorLocalization());
        jwLang = parts[0];
        categoryObj = fetchCategoryData(downloader, jwLang, parts[1]);
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        return categoryObj.getString("name", getId());
    }

    @Nonnull
    @Override
    public List<Image> getAvatars() {
        return JwOrgParsingHelper.extractImages(categoryObj.getObject("images"));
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
        return categoryObj.getString("description", "");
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
        final JsonObject readyCat = categoryObj;
        final String readyLang = jwLang;
        return List.of(new ReadyChannelTabListLinkHandler(
                getUrl(),
                getId(),
                ChannelTabs.VIDEOS,
                (service, linkHandler) -> new JwOrgChannelTabExtractor(
                        service, linkHandler, readyCat, readyLang)));
    }
}
