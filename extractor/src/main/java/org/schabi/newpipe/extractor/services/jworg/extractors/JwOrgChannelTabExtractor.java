package org.schabi.newpipe.extractor.services.jworg.extractors;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.MultiInfoItemsCollector;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabExtractor;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.services.jworg.extractors.infoItems.JwOrgCategoryInfoItemExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.infoItems.JwOrgStreamInfoItemExtractor;
import org.schabi.newpipe.extractor.utils.Utils;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class JwOrgChannelTabExtractor extends ChannelTabExtractor {

    @Nullable
    private JsonObject categoryObj;
    @Nullable
    private String jwLang;

    public JwOrgChannelTabExtractor(@Nonnull final StreamingService service,
                                    @Nonnull final ListLinkHandler linkHandler,
                                    @Nullable final JsonObject categoryObj,
                                    @Nullable final String jwLang) {
        super(service, linkHandler);
        this.categoryObj = categoryObj;
        this.jwLang = jwLang;
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        if (categoryObj == null) {
            final String[] parts = JwOrgParsingHelper.splitCompositeId(
                    getId(), getExtractorLocalization());
            jwLang = parts[0];
            categoryObj = JwOrgCategoryExtractor.fetchCategoryData(downloader, jwLang, parts[1]);
        }
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage() {
        final JsonObject cat = Objects.requireNonNull(categoryObj);
        final String lang = jwLang != null ? jwLang : JwOrgParsingHelper.DEFAULT_JW_LANG;
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(getServiceId());
        final Set<String> seenLanks = new LinkedHashSet<>();

        final JsonArray subcats = cat.getArray("subcategories");
        if (subcats != null) {
            for (int i = 0; i < subcats.size(); i++) {
                final JsonObject subcat = subcats.getObject(i);
                collector.commit(new JwOrgCategoryInfoItemExtractor(subcat, lang, false));
            }
        }

        commitMediaArray(cat.getArray("media"), lang, seenLanks, collector);

        if (subcats != null) {
            for (int i = 0; i < subcats.size(); i++) {
                final JsonObject subcat = subcats.getObject(i);
                commitMediaArray(subcat.getArray("media"), lang, seenLanks, collector);
            }
        }

        return new InfoItemsPage<>(collector, null);
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page) {
        return InfoItemsPage.emptyPage();
    }

    private static void commitMediaArray(@Nullable final JsonArray media,
                                         @Nonnull final String lang,
                                         @Nonnull final Set<String> seenLanks,
                                         @Nonnull final MultiInfoItemsCollector collector) {
        if (media == null) {
            return;
        }
        for (int i = 0; i < media.size(); i++) {
            final JsonObject item = media.getObject(i);
            final String lank = item.getString("languageAgnosticNaturalKey", "");
            if (!Utils.isBlank(lank) && seenLanks.add(lank)) {
                collector.commit(new JwOrgStreamInfoItemExtractor(item, lang, false));
            }
        }
    }
}
