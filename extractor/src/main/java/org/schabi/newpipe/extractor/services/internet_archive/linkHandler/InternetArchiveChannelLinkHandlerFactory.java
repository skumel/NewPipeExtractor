package org.schabi.newpipe.extractor.services.internet_archive.linkHandler;

import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InternetArchiveChannelLinkHandlerFactory extends ListLinkHandlerFactory {

    private static final InternetArchiveChannelLinkHandlerFactory INSTANCE
            = new InternetArchiveChannelLinkHandlerFactory();

    public static final String COLLECTION_PREFIX = "collection:";
    private static final Pattern PATH_PATTERN = Pattern.compile(
            "^/(?:details|metadata)/(?:(collection)/([^/?#]+)|(@[^/?#]+)|([^/?#]+))");

    private InternetArchiveChannelLinkHandlerFactory() {
    }

    public static InternetArchiveChannelLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        try {
            final URL parsed = Utils.stringToURL(url);
            if (!isArchiveHost(parsed.getHost())) {
                throw new ParsingException("Not an Internet Archive URL: " + url);
            }
            final Matcher matcher = PATH_PATTERN.matcher(parsed.getPath());
            if (!matcher.find()) {
                throw new ParsingException("Could not find channel or collection ID in: " + url);
            }
            if (matcher.group(2) != null) {
                return COLLECTION_PREFIX + matcher.group(2);
            }
            if (matcher.group(3) != null) {
                return matcher.group(3);
            }
            final String itemId = matcher.group(4);
            final String tab = Utils.getQueryValue(parsed, "tab");
            if ("collection".equalsIgnoreCase(tab) && !Utils.isNullOrEmpty(itemId)) {
                return COLLECTION_PREFIX + itemId;
            }
            throw new ParsingException("URL is not an Internet Archive channel/collection: " + url);
        } catch (final MalformedURLException e) {
            throw new ParsingException("Malformed URL: " + url, e);
        }
    }

    @Override
    public String getUrl(final String id,
                         final List<String> contentFilter,
                         final String sortFilter)
            throws ParsingException, UnsupportedOperationException {
        if (Utils.isNullOrEmpty(id)) {
            throw new ParsingException("Channel ID cannot be empty");
        }
        if (id.startsWith("@")) {
            return "https://archive.org/details/" + id;
        }
        final String rawId = id.startsWith(COLLECTION_PREFIX)
                ? id.substring(COLLECTION_PREFIX.length())
                : id;
        return "https://archive.org/details/" + rawId + "?tab=collection";
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        try {
            return !Utils.isNullOrEmpty(getId(url));
        } catch (final ParsingException e) {
            return false;
        }
    }

    @Override
    public String[] getAvailableContentFilter() {
        return new String[]{ChannelTabs.VIDEOS};
    }

    private static boolean isArchiveHost(final String host) {
        return host != null
                && ("archive.org".equalsIgnoreCase(host)
                || "www.archive.org".equalsIgnoreCase(host));
    }
}
