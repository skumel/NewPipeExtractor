package org.schabi.newpipe.extractor.services.internet_archive.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveParsingHelper;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

public final class InternetArchiveSearchQueryHandlerFactory extends SearchQueryHandlerFactory {

    public static final String ALL = "all";
    public static final String VIDEOS = "videos";
    public static final String TRACKS = "tracks";
    public static final String CHANNELS = "channels";

    private static final InternetArchiveSearchQueryHandlerFactory INSTANCE
            = new InternetArchiveSearchQueryHandlerFactory();

    private InternetArchiveSearchQueryHandlerFactory() {
    }

    public static InternetArchiveSearchQueryHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String[] getAvailableContentFilter() {
        return new String[]{
                ALL,
                VIDEOS,
                TRACKS,
                CHANNELS
        };
    }

    @Override
    public String[] getAvailableSortFilter() {
        return new String[0];
    }

    @Override
    public String getUrl(final String query,
                         final List<String> contentFilter,
                         final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        final String filter = contentFilter != null && !contentFilter.isEmpty()
                ? contentFilter.get(0)
                : ALL;
        final String mediaClause;
        if (VIDEOS.equals(filter)) {
            mediaClause = "mediatype:(movies)";
        } else if (TRACKS.equals(filter)) {
            mediaClause = "mediatype:(audio)";
        } else if (CHANNELS.equals(filter)) {
            mediaClause = "mediatype:(collection)";
        } else {
            mediaClause = "mediatype:(movies OR audio OR collection)";
        }
        final String trimmed = query == null ? "" : query.trim();
        final String luceneQuery = trimmed.isEmpty()
                ? mediaClause
                : "(" + trimmed + ") AND " + mediaClause;
        return InternetArchiveParsingHelper.buildAdvancedSearchUrl(
                luceneQuery, "downloads desc", 1);
    }

    @Override
    public String getSearchString(final String url) {
        try {
            final URL parsed = Utils.stringToURL(url);
            final String q = Utils.getQueryValue(parsed, "q");
            return q != null ? q : "";
        } catch (final MalformedURLException e) {
            return "";
        }
    }
}
