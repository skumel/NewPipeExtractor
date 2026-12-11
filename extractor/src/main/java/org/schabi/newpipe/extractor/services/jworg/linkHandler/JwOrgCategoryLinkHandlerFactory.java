package org.schabi.newpipe.extractor.services.jworg.linkHandler;

import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgParsingHelper;
import org.schabi.newpipe.extractor.utils.Utils;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JwOrgCategoryLinkHandlerFactory extends ListLinkHandlerFactory {

    public static final String ROOT_CATEGORY = "VideoOnDemand";

    private static final JwOrgCategoryLinkHandlerFactory INSTANCE
            = new JwOrgCategoryLinkHandlerFactory();

    private static final Pattern HASH_CAT_PATTERN = Pattern.compile(
            "^/?([^/]+)/categories/([^/?#]+)");
    private static final Pattern HASH_HOME_PATTERN = Pattern.compile(
            "^/?([^/]+)/home(?:[/?#]|$)");
    private static final Pattern PATH_LIBRARY_PATTERN = Pattern.compile(
            "^/([^/]+)/library/videos/?$");
    private static final Pattern API_CAT_PATTERN = Pattern.compile(
            "^/apis/mediator/v1/categories/([^/]+)/([^/?#]+)");

    private JwOrgCategoryLinkHandlerFactory() {
    }

    public static JwOrgCategoryLinkHandlerFactory getInstance() {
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
                final Matcher apiMatcher = API_CAT_PATTERN.matcher(parsed.getPath());
                if (apiMatcher.find()) {
                    return apiMatcher.group(1) + ":" + apiMatcher.group(2);
                }
                throw new ParsingException("Not a JW.org category API URL: " + url);
            }
            if (!"jw.org".equalsIgnoreCase(host) && !"www.jw.org".equalsIgnoreCase(host)) {
                throw new ParsingException("Not a JW.org URL: " + url);
            }

            final String fragment = parsed.getRef();
            if (!Utils.isBlank(fragment)) {
                final Matcher catMatcher = HASH_CAT_PATTERN.matcher(fragment);
                if (catMatcher.find()) {
                    final String jwLang = JwOrgParsingHelper.toJwLangCode(
                            null, catMatcher.group(1));
                    return jwLang + ":" + catMatcher.group(2);
                }
                final Matcher homeMatcher = HASH_HOME_PATTERN.matcher(fragment);
                if (homeMatcher.find()) {
                    final String jwLang = JwOrgParsingHelper.toJwLangCode(
                            null, homeMatcher.group(1));
                    return jwLang + ":" + ROOT_CATEGORY;
                }
                if (fragment.contains("mediaitems/")) {
                    throw new ParsingException("URL is a JW.org stream, not a category: " + url);
                }
            }

            final String categoryParam = Utils.getQueryValue(parsed, "category");
            if (!Utils.isBlank(categoryParam)) {
                final String wtlocale = Utils.getQueryValue(parsed, "wtlocale");
                if (!Utils.isBlank(wtlocale)) {
                    return JwOrgParsingHelper.toJwLangCode(null, wtlocale) + ":" + categoryParam;
                }
                return categoryParam;
            }

            final Matcher libMatcher = PATH_LIBRARY_PATTERN.matcher(parsed.getPath());
            if (libMatcher.find()) {
                final String jwLang = JwOrgParsingHelper.toJwLangCode(null, libMatcher.group(1));
                return jwLang + ":" + ROOT_CATEGORY;
            }

            throw new ParsingException("Not a JW.org category URL: " + url);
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
            throw new ParsingException("Category ID cannot be empty");
        }
        final String[] parts = JwOrgParsingHelper.splitCompositeId(id, null);
        final String locale = JwOrgParsingHelper.toWebLocale(parts[0]);
        if (ROOT_CATEGORY.equals(parts[1])) {
            return "https://www.jw.org/" + locale + "/library/videos/#" + locale + "/home";
        }
        return "https://www.jw.org/" + locale + "/library/videos/#"
                + locale + "/categories/" + parts[1];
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
}
