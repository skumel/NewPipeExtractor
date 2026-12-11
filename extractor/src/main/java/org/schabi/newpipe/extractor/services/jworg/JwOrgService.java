package org.schabi.newpipe.extractor.services.jworg;

import static org.schabi.newpipe.extractor.StreamingService.ServiceInfo.MediaCapability.AUDIO;
import static org.schabi.newpipe.extractor.StreamingService.ServiceInfo.MediaCapability.VIDEO;

import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabExtractor;
import org.schabi.newpipe.extractor.comments.CommentsExtractor;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskList;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.ReadyChannelTabListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.playlist.PlaylistExtractor;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgCategoriesKioskExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgCategoryExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgChannelTabExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgSearchExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgStreamExtractor;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgStreamKioskExtractor;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgCategoryLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgKioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgSearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgStreamLinkHandlerFactory;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.subscription.SubscriptionExtractor;
import org.schabi.newpipe.extractor.suggestion.SuggestionExtractor;

import java.util.EnumSet;

public class JwOrgService extends StreamingService {

    public JwOrgService(final int id) {
        super(id, "JW.org", EnumSet.of(AUDIO, VIDEO));
    }

    @Override
    public String getBaseUrl() {
        return "https://www.jw.org";
    }

    @Override
    public LinkHandlerFactory getStreamLHFactory() {
        return JwOrgStreamLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getChannelLHFactory() {
        return JwOrgCategoryLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getChannelTabLHFactory() {
        return JwOrgCategoryLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getPlaylistLHFactory() {
        return null;
    }

    @Override
    public SearchQueryHandlerFactory getSearchQHFactory() {
        return JwOrgSearchQueryHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getCommentsLHFactory() {
        return null;
    }

    @Override
    public SearchExtractor getSearchExtractor(final SearchQueryHandler queryHandler) {
        return new JwOrgSearchExtractor(this, queryHandler);
    }

    @Override
    public SuggestionExtractor getSuggestionExtractor() {
        return null;
    }

    @Override
    public SubscriptionExtractor getSubscriptionExtractor() {
        return null;
    }

    @Override
    public KioskList getKioskList() throws ExtractionException {
        final KioskList list = new KioskList(this);
        final var kioskLhf = JwOrgKioskLinkHandlerFactory.getInstance();
        try {
            list.addKioskEntry(
                    (streamingService, url, kioskId) -> new JwOrgCategoriesKioskExtractor(
                            JwOrgService.this,
                            kioskLhf.fromUrl(url),
                            kioskId
                    ),
                    kioskLhf,
                    JwOrgKioskLinkHandlerFactory.KIOSK_CATEGORIES
            );
            list.addKioskEntry(
                    (streamingService, url, kioskId) -> new JwOrgStreamKioskExtractor(
                            JwOrgService.this,
                            kioskLhf.fromUrl(url),
                            kioskId
                    ),
                    kioskLhf,
                    JwOrgKioskLinkHandlerFactory.KIOSK_FEATURED
            );
            list.addKioskEntry(
                    (streamingService, url, kioskId) -> new JwOrgStreamKioskExtractor(
                            JwOrgService.this,
                            kioskLhf.fromUrl(url),
                            kioskId
                    ),
                    kioskLhf,
                    JwOrgKioskLinkHandlerFactory.KIOSK_RECENT
            );
            list.setDefaultKiosk(JwOrgKioskLinkHandlerFactory.KIOSK_FEATURED);
        } catch (final Exception e) {
            throw new ExtractionException(e);
        }
        return list;
    }

    @Override
    public ChannelExtractor getChannelExtractor(final ListLinkHandler linkHandler) {
        return new JwOrgCategoryExtractor(this, linkHandler);
    }

    @Override
    public ChannelTabExtractor getChannelTabExtractor(final ListLinkHandler linkHandler) {
        if (linkHandler instanceof ReadyChannelTabListLinkHandler) {
            return ((ReadyChannelTabListLinkHandler) linkHandler).getChannelTabExtractor(this);
        }
        return new JwOrgChannelTabExtractor(this, linkHandler, null, null);
    }

    @Override
    public PlaylistExtractor getPlaylistExtractor(final ListLinkHandler linkHandler) {
        return null;
    }

    @Override
    public StreamExtractor getStreamExtractor(final LinkHandler linkHandler) {
        return new JwOrgStreamExtractor(this, linkHandler);
    }

    @Override
    public CommentsExtractor getCommentsExtractor(final ListLinkHandler linkHandler) {
        return null;
    }
}
