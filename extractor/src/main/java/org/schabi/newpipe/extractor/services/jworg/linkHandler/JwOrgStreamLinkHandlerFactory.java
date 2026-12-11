package org.schabi.newpipe.extractor.services.jworg.linkHandler;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgParsingHelper;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JwOrgStreamLinkHandlerFactory extends LinkHandlerFactory {

    private static final JwOrgStreamLinkHandlerFactory INSTANCE
            = new JwOrgStreamLinkHandlerFactory();

    private static final Pattern HASH_MEDIA_PATTERN = Pattern.compile(
            "^/?([^/]+)/mediaitems/[^/]+/([^/?#]+)");
    private static final Pattern API_MEDIA_PATTERN = Pattern.compile(
            "^/apis/mediator/v1/media-items/([^/]+)/([^/?#]+)");

    private JwOrgStreamLinkHandlerFactory() {
    }

    public static JwOrgStreamLinkHandlerFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public String getId(final String url) throws ParsingException, UnsupportedOperationException {
        try {
            final URL parsed = Utils.stringToURL(url);
            final String host = parsed.getHost();
            if (host == null) {
                throw new ParsingException("Missing host in URL: " + url);
            }
            if ("b.jw-cdn.org".equalsIgnoreCase(host)) {
                final Matcher apiMatcher = API_MEDIA_PATTERN.matcher(parsed.getPath());
                if (apiMatcher.find()) {
                    return apiMatcher.group(1) + ":" + apiMatcher.group(2);
                }
                throw new ParsingException("Not a JW.org media-items API URL: " + url);
            }
            if (!"jw.org".equalsIgnoreCase(host) && !"www.jw.org".equalsIgnoreCase(host)) {
                throw new ParsingException("Not a JW.org URL: " + url);
            }

            final String fragment = parsed.getRef();
            if (!Utils.isBlank(fragment)) {
                final Matcher hashMatcher = HASH_MEDIA_PATTERN.matcher(fragment);
                if (hashMatcher.find()) {
                    final String jwLang = JwOrgParsingHelper.toJwLangCode(
                            null, hashMatcher.group(1));
                    return jwLang + ":" + hashMatcher.group(2);
                }
            }

            final String lankParam = Utils.getQueryValue(parsed, "lank");
            final String itemParam = Utils.getQueryValue(parsed, "item");
            final String mediaKey = !Utils.isBlank(lankParam) ? lankParam : itemParam;
            if (!Utils.isBlank(mediaKey)) {
                final String wtlocale = Utils.getQueryValue(parsed, "wtlocale");
                if (!Utils.isBlank(wtlocale)) {
                    return JwOrgParsingHelper.toJwLangCode(null, wtlocale) + ":" + mediaKey;
                }
                return mediaKey;
            }
            throw new ParsingException("Could not find JW.org media key in URL: " + url);
        } catch (final MalformedURLException e) {
            throw new ParsingException("Malformed URL: " + url, e);
        }
    }

    @Override
    public String getUrl(final String id) throws ParsingException, UnsupportedOperationException {
        if (Utils.isNullOrEmpty(id)) {
            throw new ParsingException("Media ID cannot be empty");
        }
        final String[] parts = JwOrgParsingHelper.splitCompositeId(id, null);
        return "https://www.jw.org/finder?wtlocale=" + parts[0] + "&lank=" + parts[1];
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
