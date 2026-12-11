package org.schabi.newpipe.extractor.services.jworg.extractors.infoItems;

import com.grack.nanojson.JsonObject;

import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgParsingHelper;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.utils.Utils;

import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class JwOrgStreamInfoItemExtractor implements StreamInfoItemExtractor {

    private final JsonObject item;
    private final String jwLang;
    private final boolean isSearchResult;

    public JwOrgStreamInfoItemExtractor(@Nonnull final JsonObject item,
                                        @Nonnull final String jwLang,
                                        final boolean isSearchResult) {
        this.item = item;
        this.jwLang = jwLang;
        this.isSearchResult = isSearchResult;
    }

    @Override
    public StreamType getStreamType() {
        final String type = item.getString("type", "");
        if ("audio".equalsIgnoreCase(type)) {
            return StreamType.AUDIO_STREAM;
        }
        return StreamType.VIDEO_STREAM;
    }

    @Override
    public boolean isAd() {
        return false;
    }

    @Override
    public long getDuration() {
        if (isSearchResult) {
            return JwOrgParsingHelper.parseDurationLabel(item.getString("duration"));
        }
        return Math.round(item.getDouble("duration", -1));
    }

    @Override
    public long getViewCount() {
        return -1;
    }

    @Override
    public String getUploaderName() {
        if (isSearchResult) {
            final String context = item.getString("context");
            return !Utils.isBlank(context) ? context : "JW.org";
        }
        return "JW.org";
    }

    @Override
    public String getUploaderUrl() {
        if (!isSearchResult) {
            final String primaryCategory = item.getString("primaryCategory");
            if (!Utils.isBlank(primaryCategory)) {
                final String locale = JwOrgParsingHelper.toWebLocale(jwLang);
                return "https://www.jw.org/" + locale + "/library/videos/#"
                        + locale + "/categories/" + primaryCategory;
            }
        }
        return "";
    }

    @Override
    public boolean isUploaderVerified() {
        return false;
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        return item.getString("firstPublished");
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() throws ParsingException {
        return JwOrgParsingHelper.parseIsoDate(getTextualUploadDate());
    }

    @Override
    public String getName() throws ParsingException {
        return item.getString("title", "");
    }

    @Override
    public String getUrl() throws ParsingException {
        final String lank = isSearchResult
                ? item.getString("lank")
                : item.getString("languageAgnosticNaturalKey");
        if (!Utils.isBlank(lank)) {
            return "https://www.jw.org/finder?wtlocale=" + jwLang + "&lank=" + lank;
        }
        final JsonObject links = item.getObject("links");
        if (links != null && !Utils.isBlank(links.getString("jw.org"))) {
            return links.getString("jw.org");
        }
        throw new ParsingException("Missing media key on JW.org stream item");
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
