package org.schabi.newpipe.extractor.services.jworg.extractors.infoItems;

import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgParsingHelper;
import org.schabi.newpipe.extractor.utils.Utils;

import java.util.List;

import javax.annotation.Nonnull;

public class JwOrgCategoryInfoItemExtractor implements ChannelInfoItemExtractor {

    private final JsonObject item;
    private final String jwLang;
    private final boolean isSearchResult;

    public JwOrgCategoryInfoItemExtractor(@Nonnull final JsonObject item,
                                          @Nonnull final String jwLang,
                                          final boolean isSearchResult) {
        this.item = item;
        this.jwLang = jwLang;
        this.isSearchResult = isSearchResult;
    }

    @Override
    public String getDescription() {
        if (isSearchResult) {
            return item.getString("context", "");
        }
        return item.getString("description", "");
    }

    @Override
    public long getSubscriberCount() {
        return -1;
    }

    @Override
    public long getStreamCount() {
        return -1;
    }

    @Override
    public boolean isVerified() {
        return false;
    }

    @Override
    public String getName() throws ParsingException {
        return item.getString("title", item.getString("name", ""));
    }

    @Override
    public String getUrl() throws ParsingException {
        final String key;
        if (isSearchResult) {
            final String lank = item.getString("lank", "");
            key = lank.startsWith("mc-") ? lank.substring(3) : lank;
        } else {
            key = item.getString("key", "");
        }
        if (Utils.isBlank(key)) {
            throw new ParsingException("Missing category key on JW.org category item");
        }
        final String locale = JwOrgParsingHelper.toWebLocale(jwLang);
        return "https://www.jw.org/" + locale + "/library/videos/#"
                + locale + "/categories/" + key;
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        if (isSearchResult) {
            final JsonObject image = item.getObject("image");
            if (image != null && !Utils.isBlank(image.getString("url"))) {
                return List.of(new Image(
                        image.getString("url"),
                        Image.HEIGHT_UNKNOWN,
                        Image.WIDTH_UNKNOWN,
                        Image.ResolutionLevel.MEDIUM));
            }
            return List.of();
        }
        return JwOrgParsingHelper.extractImages(item.getObject("images"));
    }
}
