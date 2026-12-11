package org.schabi.newpipe.extractor.services.jworg.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskExtractor;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.jworg.extractors.infoItems.JwOrgStreamInfoItemExtractor;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgKioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;
import org.schabi.newpipe.extractor.utils.Utils;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class JwOrgStreamKioskExtractor extends KioskExtractor<StreamInfoItem> {

    private JsonObject categoryObj;
    private String jwLang;

    public JwOrgStreamKioskExtractor(final StreamingService streamingService,
                                     final ListLinkHandler linkHandler,
                                     final String kioskId) {
        super(streamingService, linkHandler, kioskId);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        jwLang = JwOrgParsingHelper.toJwLangCode(getExtractorLocalization(), null);
        final String categoryKey = JwOrgKioskLinkHandlerFactory.KIOSK_FEATURED.equals(getId())
                ? "VODStudio"
                : "LatestVideos";
        categoryObj = JwOrgCategoryExtractor.fetchCategoryData(downloader, jwLang, categoryKey);
    }

    @Nonnull
    @Override
    public InfoItemsPage<StreamInfoItem> getInitialPage() {
        final StreamInfoItemsCollector collector = new StreamInfoItemsCollector(getServiceId());
        final Set<String> seenLanks = new LinkedHashSet<>();

        commitMediaArray(categoryObj.getArray("media"), seenLanks, collector);

        final JsonArray subcats = categoryObj.getArray("subcategories");
        if (subcats != null) {
            for (int i = 0; i < subcats.size(); i++) {
                final JsonObject subcat = subcats.getObject(i);
                commitMediaArray(subcat.getArray("media"), seenLanks, collector);
            }
        }
        return new InfoItemsPage<>(collector, null);
    }

    @Override
    public InfoItemsPage<StreamInfoItem> getPage(final Page page) {
        return InfoItemsPage.emptyPage();
    }

    @Nonnull
    @Override
    public String getName() {
        return getId();
    }

    private void commitMediaArray(@Nullable final JsonArray media,
                                  @Nonnull final Set<String> seenLanks,
                                  @Nonnull final StreamInfoItemsCollector collector) {
        if (media == null) {
            return;
        }
        for (int i = 0; i < media.size(); i++) {
            final JsonObject item = media.getObject(i);
            final String lank = item.getString("languageAgnosticNaturalKey", "");
            if (!Utils.isBlank(lank) && seenLanks.add(lank)) {
                collector.commit(new JwOrgStreamInfoItemExtractor(item, jwLang, false));
            }
        }
    }
}
