package org.schabi.newpipe.extractor.services.internet_archive.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MetaInfo;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.infoItems.InternetArchiveChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.infoItems.InternetArchiveStreamInfoItemExtractor;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;

public class InternetArchiveSearchExtractor extends SearchExtractor {

    private JsonObject initialDoc;
    private String initialUrl;

    public InternetArchiveSearchExtractor(final StreamingService service,
                                          final SearchQueryHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        initialUrl = getUrl();
        initialDoc = fetchSearchJson(downloader, initialUrl);
    }

    @Nonnull
    @Override
    public String getSearchSuggestion() {
        return "";
    }

    @Override
    public boolean isCorrectedSearch() {
        return false;
    }

    @Nonnull
    @Override
    public List<MetaInfo> getMetaInfo() {
        return Collections.emptyList();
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
            throw new ExtractionException("Could not parse Internet Archive search JSON", e);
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
                final JsonObject item = docs.getObject(i);
                final String mediaType = item.getString("mediatype", "");
                if ("collection".equalsIgnoreCase(mediaType)) {
                    collector.commit(new InternetArchiveChannelInfoItemExtractor(item));
                } else {
                    collector.commit(new InternetArchiveStreamInfoItemExtractor(item));
                }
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
