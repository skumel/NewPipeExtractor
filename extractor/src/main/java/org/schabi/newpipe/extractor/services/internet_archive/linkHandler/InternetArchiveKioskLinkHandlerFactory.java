package org.schabi.newpipe.extractor.services.internet_archive.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;

public final class InternetArchiveKioskLinkHandlerFactory extends ListLinkHandlerFactory {

    public static final String KIOSK_FEATURED = "Featured";
    public static final String KIOSK_RECENT = "recent";
    public static final String FEATURED_URL = "https://archive.org/details/movies?sort=-downloads";
    public static final String RECENT_URL = "https://archive.org/details/movies?sort=-publicdate";

    private static final InternetArchiveKioskLinkHandlerFactory INSTANCE
            = new InternetArchiveKioskLinkHandlerFactory();

    private InternetArchiveKioskLinkHandlerFactory() {
    }

    public static InternetArchiveKioskLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        try {
            final URL parsed = Utils.stringToURL(url);
            final String host = parsed.getHost();
            if (host == null
                    || (!"archive.org".equalsIgnoreCase(host)
                    && !"www.archive.org".equalsIgnoreCase(host))) {
                throw new ParsingException("Not an Internet Archive kiosk URL: " + url);
            }
            if (!"/details/movies".equalsIgnoreCase(parsed.getPath())) {
                throw new ParsingException("Not a movies kiosk URL: " + url);
            }
            final String sort = Utils.getQueryValue(parsed, "sort");
            if ("-publicdate".equals(sort)) {
                return KIOSK_RECENT;
            }
            return KIOSK_FEATURED;
        } catch (final MalformedURLException e) {
            throw new ParsingException("Malformed URL: " + url, e);
        }
    }

    @Override
    public String getUrl(final String id,
                         final List<String> contentFilter,
                         final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        if (KIOSK_RECENT.equals(id)) {
            return RECENT_URL;
        }
        return FEATURED_URL;
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        try {
            return !Utils.isNullOrEmpty(getId(url));
        } catch (final ParsingException e) {
            return false;
        }
    }
}
