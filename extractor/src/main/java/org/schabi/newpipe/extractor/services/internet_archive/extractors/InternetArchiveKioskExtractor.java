package org.schabi.newpipe.extractor.services.internet_archive.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskExtractor;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.infoItems.InternetArchiveStreamInfoItemExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveKioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;

import java.io.IOException;

import javax.annotation.Nonnull;

public class InternetArchiveKioskExtractor extends KioskExtractor<StreamInfoItem> {

    private static final String FEATURED_QUERY
            = "mediatype:(movies) AND NOT identifier:(twitch-vod-*) AND NOT identifier:(youtube-*)";
    private static final String RECENT_QUERY
            = "mediatype:(movies) AND NOT identifier:(twitch-vod-*) AND NOT identifier:(youtube-*)";

    private JsonObject initialDoc;
    private String initialUrl;

    public InternetArchiveKioskExtractor(final StreamingService streamingService,
                                         final ListLinkHandler linkHandler,
                                         final String kioskId) {
        super(streamingService, linkHandler, kioskId);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        if (InternetArchiveKioskLinkHandlerFactory.KIOSK_RECENT.equals(getId())) {
            initialUrl = InternetArchiveParsingHelper.buildAdvancedSearchUrl(
                    RECENT_QUERY, "publicdate desc", 1);
        } else {
            initialUrl = InternetArchiveParsingHelper.buildAdvancedSearchUrl(
                    FEATURED_QUERY, "downloads desc", 1);
        }
        initialDoc = fetchSearchJson(downloader, initialUrl);
    }

    @Nonnull
    @Override
    public InfoItemsPage<StreamInfoItem> getInitialPage() throws IOException, ExtractionException {
        return parsePage(initialDoc, initialUrl);
    }

    @Override
    public InfoItemsPage<StreamInfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        if (page == null || page.getUrl() == null) {
            return InfoItemsPage.emptyPage();
        }
        final JsonObject doc = fetchSearchJson(getDownloader(), page.getUrl());
        return parsePage(doc, page.getUrl());
    }

    @Nonnull
    @Override
    public String getName() {
        return getId();
    }

    private JsonObject fetchSearchJson(@Nonnull final Downloader downloader,
                                       @Nonnull final String url)
            throws IOException, ExtractionException {
        final String body = downloader.get(url, getExtractorLocalization()).responseBody();
        try {
            return JsonParser.object().from(body);
        } catch (final JsonParserException e) {
            throw new ExtractionException("Could not parse Internet Archive kiosk JSON", e);
        }
    }

    private InfoItemsPage<StreamInfoItem> parsePage(@Nonnull final JsonObject doc,
                                                    @Nonnull final String requestUrl) {
        final JsonObject response = doc.getObject("response");
        if (response == null) {
            return InfoItemsPage.emptyPage();
        }
        final StreamInfoItemsCollector collector = new StreamInfoItemsCollector(getServiceId());
        final JsonArray docs = response.getArray("docs");
        if (docs != null) {
            for (int i = 0; i < docs.size(); i++) {
                collector.commit(new InternetArchiveStreamInfoItemExtractor(docs.getObject(i)));
            }
        }
        final int currentPage = InternetArchiveParsingHelper.parsePageNumber(requestUrl);
        final int start = response.getInt("start", 0);
        final int numFound = response.getInt("numFound", 0);
        final int count = docs != null ? docs.size() : 0;
        final Page nextPage = (count > 0 && start + count < numFound)
                ? new Page(InternetArchiveParsingHelper.withPageNumber(requestUrl, currentPage + 1))
                : null;
        return new InfoItemsPage<>(collector, nextPage);
    }
}
