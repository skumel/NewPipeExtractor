package org.schabi.newpipe.extractor.services.jworg.extractors;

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
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.infoItems.JwOrgCategoryInfoItemExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.infoItems.JwOrgStreamInfoItemExtractor;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgCategoryLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgSearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.utils.Utils;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class JwOrgSearchExtractor extends SearchExtractor {

    private static final Pattern SEARCH_LANG_PATTERN = Pattern.compile("/results/([^/?#]+)/");

    private JsonObject initialDoc;
    private JsonObject fallbackCategory;
    private String jwLang;

    public JwOrgSearchExtractor(final StreamingService service,
                                final SearchQueryHandler linkHandler) {
        super(service, linkHandler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        jwLang = JwOrgParsingHelper.toJwLangCode(getExtractorLocalization(), null);
        final String searchUrl = JwOrgParsingHelper.SEARCH_API_BASE
                + "/results/" + jwLang + "/videos?q="
                + Utils.encodeUrlUtf8(getSearchString() == null ? "" : getSearchString().trim());
        initialDoc = fetchSearchWithRetry(downloader, searchUrl);
        if (initialDoc == null) {
            fallbackCategory = JwOrgCategoryExtractor.fetchCategoryData(
                    downloader, jwLang, JwOrgCategoryLinkHandlerFactory.ROOT_CATEGORY);
        }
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
        if (initialDoc != null) {
            return parseSearchPage(initialDoc);
        }
        return parseFallbackCategory();
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        if (page == null || Utils.isBlank(page.getUrl())) {
            return InfoItemsPage.emptyPage();
        }
        if (Utils.isBlank(jwLang)) {
            jwLang = resolveJwLangFromUrl(page.getUrl());
        }
        final JsonObject doc = fetchSearchWithRetry(getDownloader(), page.getUrl());
        if (doc == null) {
            return InfoItemsPage.emptyPage();
        }
        return parseSearchPage(doc);
    }

    @Nonnull
    private String resolveJwLangFromUrl(@Nullable final String url) {
        if (!Utils.isBlank(url)) {
            final Matcher matcher = SEARCH_LANG_PATTERN.matcher(url);
            if (matcher.find()) {
                return JwOrgParsingHelper.toJwLangCode(
                        getExtractorLocalization(), matcher.group(1));
            }
        }
        return JwOrgParsingHelper.toJwLangCode(getExtractorLocalization(), null);
    }

    @Nullable
    private JsonObject fetchSearchWithRetry(@Nonnull final Downloader downloader,
                                            @Nonnull final String url)
            throws IOException, ExtractionException {
        for (int attempt = 0; attempt < 2; attempt++) {
            final String jwt = JwOrgParsingHelper.fetchSearchJwt(downloader);
            if (Utils.isBlank(jwt)) {
                return null;
            }
            final Response resp = downloader.get(
                    url,
                    Map.of("Authorization", List.of("Bearer " + jwt)),
                    getExtractorLocalization());
            if (resp.responseCode() == 401) {
                JwOrgParsingHelper.clearCachedJwt();
                continue;
            }
            if (resp.responseCode() >= 200 && resp.responseCode() < 300) {
                try {
                    return JsonParser.object().from(resp.responseBody());
                } catch (final JsonParserException e) {
                    throw new ExtractionException("Could not parse JW.org search JSON", e);
                }
            }
            return null;
        }
        return null;
    }

    private InfoItemsPage<InfoItem> parseSearchPage(@Nonnull final JsonObject doc) {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(getServiceId());
        final List<String> filters = getLinkHandler().getContentFilters();
        final boolean includeVideos = filters.isEmpty()
                || filters.contains(JwOrgSearchQueryHandlerFactory.ALL)
                || filters.contains(JwOrgSearchQueryHandlerFactory.VIDEOS);
        final boolean includeChannels = filters.isEmpty()
                || filters.contains(JwOrgSearchQueryHandlerFactory.ALL)
                || filters.contains(JwOrgSearchQueryHandlerFactory.CHANNELS);

        final JsonArray results = doc.getArray("results");
        if (results != null) {
            for (int i = 0; i < results.size(); i++) {
                final JsonObject item = results.getObject(i);
                final String subtype = item.getString("subtype", "");
                if ("videoCategory".equalsIgnoreCase(subtype) && includeChannels) {
                    collector.commit(new JwOrgCategoryInfoItemExtractor(item, jwLang, true));
                } else if ("video".equalsIgnoreCase(subtype) && includeVideos) {
                    collector.commit(new JwOrgStreamInfoItemExtractor(item, jwLang, true));
                }
            }
        }

        Page nextPage = null;
        final JsonObject pagination = doc.getObject("pagination");
        if (pagination != null) {
            final JsonArray links = pagination.getArray("links");
            if (links != null) {
                for (int i = 0; i < links.size(); i++) {
                    final JsonObject linkObj = links.getObject(i);
                    if ("next".equalsIgnoreCase(linkObj.getString("type"))) {
                        final String link = linkObj.getString("link");
                        if (!Utils.isBlank(link)) {
                            nextPage = new Page(JwOrgParsingHelper.SEARCH_API_BASE + link);
                        }
                        break;
                    }
                }
            }
        }
        return new InfoItemsPage<>(collector, nextPage);
    }

    private InfoItemsPage<InfoItem> parseFallbackCategory() {
        final MultiInfoItemsCollector collector = new MultiInfoItemsCollector(getServiceId());
        if (fallbackCategory == null) {
            return new InfoItemsPage<>(collector, null);
        }
        final List<String> filters = getLinkHandler().getContentFilters();
        final boolean includeVideos = filters.isEmpty()
                || filters.contains(JwOrgSearchQueryHandlerFactory.ALL)
                || filters.contains(JwOrgSearchQueryHandlerFactory.VIDEOS);
        final boolean includeChannels = filters.isEmpty()
                || filters.contains(JwOrgSearchQueryHandlerFactory.ALL)
                || filters.contains(JwOrgSearchQueryHandlerFactory.CHANNELS);

        final String query = getSearchString() == null
                ? ""
                : getSearchString().trim().toLowerCase(Locale.ROOT);
        final JsonArray subcats = fallbackCategory.getArray("subcategories");
        if (subcats != null) {
            for (int i = 0; i < subcats.size(); i++) {
                final JsonObject subcat = subcats.getObject(i);
                final String name = subcat.getString("name", "").toLowerCase(Locale.ROOT);
                if (includeChannels && (query.isEmpty() || name.contains(query))) {
                    collector.commit(new JwOrgCategoryInfoItemExtractor(subcat, jwLang, false));
                }
                if (includeVideos) {
                    final JsonArray media = subcat.getArray("media");
                    if (media != null) {
                        for (int j = 0; j < media.size(); j++) {
                            final JsonObject video = media.getObject(j);
                            final String title = video.getString("title", "")
                                    .toLowerCase(Locale.ROOT);
                            if (query.isEmpty() || title.contains(query)) {
                                collector.commit(
                                        new JwOrgStreamInfoItemExtractor(video, jwLang, false));
                            }
                        }
                    }
                }
            }
        }
        return new InfoItemsPage<>(collector, null);
    }
}
