package org.schabi.newpipe.extractor.services.jworg.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.utils.Utils;

import java.util.List;

public final class JwOrgKioskLinkHandlerFactory extends ListLinkHandlerFactory {

    public static final String KIOSK_RECENT = "recent";
    public static final String KIOSK_FEATURED = "Featured";
    public static final String KIOSK_CATEGORIES = "Categories";

    public static final String RECENT_URL
            = "https://b.jw-cdn.org/apis/mediator/v1/categories/E/LatestVideos?detailed=1";
    public static final String FEATURED_URL
            = "https://b.jw-cdn.org/apis/mediator/v1/categories/E/VODStudio?detailed=1";
    public static final String CATEGORIES_URL
            = "https://b.jw-cdn.org/apis/mediator/v1/categories/E/VideoOnDemand?detailed=1";

    private static final JwOrgKioskLinkHandlerFactory INSTANCE
            = new JwOrgKioskLinkHandlerFactory();

    private JwOrgKioskLinkHandlerFactory() {
    }

    public static JwOrgKioskLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        if (url != null && url.contains("/LatestVideos")) {
            return KIOSK_RECENT;
        }
        if (url != null && url.contains("/VODStudio")) {
            return KIOSK_FEATURED;
        }
        if (url != null && (url.contains("/VideoOnDemand") || url.contains("#en/home"))) {
            return KIOSK_CATEGORIES;
        }
        throw new ParsingException("Not a JW.org kiosk URL: " + url);
    }

    @Override
    public String getUrl(final String id,
                         final List<String> contentFilter,
                         final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        if (KIOSK_FEATURED.equals(id)) {
            return FEATURED_URL;
        }
        if (KIOSK_CATEGORIES.equals(id)) {
            return CATEGORIES_URL;
        }
        return RECENT_URL;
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
