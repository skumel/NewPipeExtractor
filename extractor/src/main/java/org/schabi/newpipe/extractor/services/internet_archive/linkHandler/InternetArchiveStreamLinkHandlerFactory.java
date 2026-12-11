package org.schabi.newpipe.extractor.services.internet_archive.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InternetArchiveStreamLinkHandlerFactory extends LinkHandlerFactory {

    private static final InternetArchiveStreamLinkHandlerFactory INSTANCE
            = new InternetArchiveStreamLinkHandlerFactory();

    public static final String DETAILS_PATH = "https://archive.org/details/";
    public static final String METADATA_API_ENDPOINT = "https://archive.org/metadata/";

    private static final Pattern ITEM_PATTERN = Pattern.compile(
            "^/(?:details|embed|download)/([^/?#]+)");
    private static final Set<String> NON_ITEM_PATHS = Set.of(
            "movies", "audio", "texts", "software", "image", "etree", "web", "collection");

    private InternetArchiveStreamLinkHandlerFactory() {
    }

    public static InternetArchiveStreamLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        if (InternetArchiveChannelLinkHandlerFactory.getInstance().onAcceptUrl(url)
                || InternetArchiveKioskLinkHandlerFactory.getInstance().onAcceptUrl(url)) {
            throw new ParsingException("URL is a channel or kiosk, not a stream: " + url);
        }
        try {
            final URL parsed = Utils.stringToURL(url);
            final String host = parsed.getHost();
            if (host == null
                    || (!"archive.org".equalsIgnoreCase(host)
                    && !"www.archive.org".equalsIgnoreCase(host))) {
                throw new ParsingException("Not an Internet Archive URL: " + url);
            }
            final Matcher matcher = ITEM_PATTERN.matcher(parsed.getPath());
            if (!matcher.find()) {
                throw new ParsingException("Could not extract Internet Archive ID from: " + url);
            }
            final String id = matcher.group(1);
            if (Utils.isNullOrEmpty(id)
                    || id.startsWith("@")
                    || NON_ITEM_PATHS.contains(id.toLowerCase())) {
                throw new ParsingException("Not an Internet Archive item ID: " + id);
            }
            return id;
        } catch (final MalformedURLException e) {
            throw new ParsingException("Malformed URL: " + url, e);
        }
    }

    @Override
    public String getUrl(final String id) throws ParsingException, UnsupportedOperationException {
        if (Utils.isNullOrEmpty(id)) {
            throw new ParsingException("Item ID cannot be empty");
        }
        return DETAILS_PATH + id;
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
