package org.schabi.newpipe.extractor.services.jworg.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelInfoItem;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemsCollector;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskExtractor;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.jworg.extractors.infoItems.JwOrgCategoryInfoItemExtractor;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgCategoryLinkHandlerFactory;

import java.io.IOException;

import javax.annotation.Nonnull;

public class JwOrgCategoriesKioskExtractor extends KioskExtractor<ChannelInfoItem> {

    private JsonObject rootCategory;
    private String jwLang;

    public JwOrgCategoriesKioskExtractor(final StreamingService streamingService,
                                         final ListLinkHandler linkHandler,
                                         final String kioskId) {
        super(streamingService, linkHandler, kioskId);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        jwLang = JwOrgParsingHelper.toJwLangCode(getExtractorLocalization(), null);
        rootCategory = JwOrgCategoryExtractor.fetchCategoryData(
                downloader, jwLang, JwOrgCategoryLinkHandlerFactory.ROOT_CATEGORY);
    }

    @Nonnull
    @Override
    public InfoItemsPage<ChannelInfoItem> getInitialPage() {
        final ChannelInfoItemsCollector collector = new ChannelInfoItemsCollector(getServiceId());
        final JsonArray subcats = rootCategory.getArray("subcategories");
        if (subcats != null) {
            for (int i = 0; i < subcats.size(); i++) {
                collector.commit(new JwOrgCategoryInfoItemExtractor(
                        subcats.getObject(i), jwLang, false));
            }
        }
        return new InfoItemsPage<>(collector, null);
    }

    @Override
    public InfoItemsPage<ChannelInfoItem> getPage(final Page page) {
        return InfoItemsPage.emptyPage();
    }

    @Nonnull
    @Override
    public String getName() {
        return getId();
    }
}
