package org.schabi.newpipe.extractor.services.internet_archive;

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
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveChannelExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveChannelTabExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveKioskExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveSearchExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.extractors.InternetArchiveStreamExtractor;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveChannelLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveKioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveSearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveStreamLinkHandlerFactory;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.subscription.SubscriptionExtractor;
import org.schabi.newpipe.extractor.suggestion.SuggestionExtractor;

import java.util.EnumSet;

public class InternetArchiveService extends StreamingService {

    public InternetArchiveService(final int id) {
        super(id, "Internet Archive", EnumSet.of(AUDIO, VIDEO));
    }

    @Override
    public String getBaseUrl() {
        return "https://archive.org";
    }

    @Override
    public LinkHandlerFactory getStreamLHFactory() {
        return InternetArchiveStreamLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getChannelLHFactory() {
        return InternetArchiveChannelLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getChannelTabLHFactory() {
        return InternetArchiveChannelLinkHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getPlaylistLHFactory() {
        return null;
    }

    @Override
    public SearchQueryHandlerFactory getSearchQHFactory() {
        return InternetArchiveSearchQueryHandlerFactory.getInstance();
    }

    @Override
    public ListLinkHandlerFactory getCommentsLHFactory() {
        return null;
    }

    @Override
    public SearchExtractor getSearchExtractor(final SearchQueryHandler queryHandler) {
        return new InternetArchiveSearchExtractor(this, queryHandler);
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
        final var kioskLhf = InternetArchiveKioskLinkHandlerFactory.getInstance();
        try {
            list.addKioskEntry(
                    (streamingService, url, kioskId) -> new InternetArchiveKioskExtractor(
                            InternetArchiveService.this,
                            kioskLhf.fromUrl(url),
                            kioskId
                    ),
                    kioskLhf,
                    InternetArchiveKioskLinkHandlerFactory.KIOSK_FEATURED
            );
            list.addKioskEntry(
                    (streamingService, url, kioskId) -> new InternetArchiveKioskExtractor(
                            InternetArchiveService.this,
                            kioskLhf.fromUrl(url),
                            kioskId
                    ),
                    kioskLhf,
                    InternetArchiveKioskLinkHandlerFactory.KIOSK_RECENT
            );
            list.setDefaultKiosk(InternetArchiveKioskLinkHandlerFactory.KIOSK_FEATURED);
        } catch (final Exception e) {
            throw new ExtractionException(e);
        }
        return list;
    }

    @Override
    public ChannelExtractor getChannelExtractor(final ListLinkHandler linkHandler) {
        return new InternetArchiveChannelExtractor(this, linkHandler);
    }

    @Override
    public ChannelTabExtractor getChannelTabExtractor(final ListLinkHandler linkHandler) {
        if (linkHandler instanceof ReadyChannelTabListLinkHandler) {
            return ((ReadyChannelTabListLinkHandler) linkHandler).getChannelTabExtractor(this);
        }
        return new InternetArchiveChannelTabExtractor(this, linkHandler);
    }

    @Override
    public PlaylistExtractor getPlaylistExtractor(final ListLinkHandler linkHandler) {
        return null;
    }

    @Override
    public StreamExtractor getStreamExtractor(final LinkHandler linkHandler) {
        return new InternetArchiveStreamExtractor(this, linkHandler);
    }

    @Override
    public CommentsExtractor getCommentsExtractor(final ListLinkHandler linkHandler) {
        return null;
    }
}
