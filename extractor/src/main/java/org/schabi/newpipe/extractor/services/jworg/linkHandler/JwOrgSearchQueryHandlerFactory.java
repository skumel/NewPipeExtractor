package org.schabi.newpipe.extractor.services.jworg.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgParsingHelper;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

public final class JwOrgSearchQueryHandlerFactory extends SearchQueryHandlerFactory {

    public static final String ALL = "all";
    public static final String VIDEOS = "videos";
    public static final String CHANNELS = "channels";

    private static final JwOrgSearchQueryHandlerFactory INSTANCE
            = new JwOrgSearchQueryHandlerFactory();

    private JwOrgSearchQueryHandlerFactory() {
    }

    public static JwOrgSearchQueryHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String[] getAvailableContentFilter() {
        return new String[]{
                ALL,
                VIDEOS,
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
        final String encoded = Utils.encodeUrlUtf8(query == null ? "" : query.trim());
        return JwOrgParsingHelper.SEARCH_API_BASE
                + "/results/" + JwOrgParsingHelper.DEFAULT_JW_LANG + "/videos?q=" + encoded;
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
