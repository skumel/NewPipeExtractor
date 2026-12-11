package org.schabi.newpipe.extractor.services.internet_archive.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabExtractor;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.infoItems.InternetArchiveStreamInfoItemExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveChannelLinkHandlerFactory;

import java.io.IOException;

import javax.annotation.Nonnull;

public class InternetArchiveChannelTabExtractor extends ChannelTabExtractor {

    private JsonObject initialDoc;
    private String initialUrl;

    public InternetArchiveChannelTabExtractor(@Nonnull final StreamingService service,
                                              @Nonnull final ListLinkHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String id = getId();
        final String luceneQuery;
        if (id.startsWith("@")) {
            final String handle = id.substring(1);
            luceneQuery = "uploader:(" + handle + ") AND mediatype:(movies OR audio)";
        } else {
            final String collectionId = id.startsWith(
                    InternetArchiveChannelLinkHandlerFactory.COLLECTION_PREFIX)
                    ? id.substring(
                            InternetArchiveChannelLinkHandlerFactory.COLLECTION_PREFIX.length())
                    : id;
            luceneQuery = "collection:(" + collectionId + ") AND mediatype:(movies OR audio)";
        }
        initialUrl = InternetArchiveParsingHelper.buildAdvancedSearchUrl(
                luceneQuery, "downloads desc", 1);
        initialDoc = fetchSearchJson(downloader, initialUrl);
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage() {
        return parsePage(initialDoc, initialUrl);
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        if (page == null || page.getUrl() == null) {
            return InfoItemsPage.emptyPage();
        }
        final JsonObject doc = fetchSearchJson(getDownloader(), page.getUrl());
        return parsePage(doc, page.getUrl());
    }

    private JsonObject fetchSearchJson(@Nonnull final Downloader downloader,
                                       @Nonnull final String url)
            throws IOException, ExtractionException {
        final String body = downloader.get(url, getExtractorLocalization()).responseBody();
        try {
            return JsonParser.object().from(body);
        } catch (final JsonParserException e) {
            throw new ExtractionException("Could not parse Internet Archive channel JSON", e);
        }
    }

    private InfoItemsPage<InfoItem> parsePage(@Nonnull final JsonObject doc,
                                              @Nonnull final String requestUrl) {
        final JsonObject response = doc.getObject("response");
        if (response == null) {
            return InfoItemsPage.emptyPage();
        }
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(getServiceId());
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
