package org.schabi.newpipe.extractor.services.internet_archive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.InitNewPipeTest;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveChannelLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveKioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveSearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.services.internet_archive.linkHandler.InternetArchiveStreamLinkHandlerFactory;

import java.util.List;

public class InternetArchiveLinkHandlerTest {

    private static InternetArchiveStreamLinkHandlerFactory streamLhf;
    private static InternetArchiveChannelLinkHandlerFactory channelLhf;
    private static InternetArchiveKioskLinkHandlerFactory kioskLhf;
    private static InternetArchiveSearchQueryHandlerFactory searchQhf;

    @BeforeAll
    public static void setUp() {
        InitNewPipeTest.initEmpty();
        streamLhf = InternetArchiveStreamLinkHandlerFactory.getInstance();
        channelLhf = InternetArchiveChannelLinkHandlerFactory.getInstance();
        kioskLhf = InternetArchiveKioskLinkHandlerFactory.getInstance();
        searchQhf = InternetArchiveSearchQueryHandlerFactory.getInstance();
    }

    @Test
    public void testStreamUrls() throws ParsingException {
        assertTrue(streamLhf.acceptUrl("https://archive.org/details/TripDown1905"));
        assertTrue(streamLhf.acceptUrl("https://www.archive.org/embed/TripDown1905"));
        assertEquals("TripDown1905",
                streamLhf.fromUrl("https://archive.org/details/TripDown1905").getId());
        assertEquals("https://archive.org/details/TripDown1905",
                streamLhf.fromId("TripDown1905").getUrl());

        assertFalse(streamLhf.acceptUrl("https://archive.org/details/@prelinger"));
        assertFalse(streamLhf.acceptUrl("https://archive.org/details/prelinger?tab=collection"));
        assertFalse(streamLhf.acceptUrl("https://archive.org/details/movies"));
    }

    @Test
    public void testChannelUrls() throws ParsingException {
        assertTrue(channelLhf.acceptUrl("https://archive.org/details/@prelinger"));
        assertEquals("@prelinger",
                channelLhf.fromUrl("https://archive.org/details/@prelinger").getId());
        assertEquals("https://archive.org/details/@prelinger",
                channelLhf.fromId("@prelinger").getUrl());

        assertTrue(channelLhf.acceptUrl("https://archive.org/details/prelinger?tab=collection"));
        assertEquals("collection:prelinger",
                channelLhf.fromUrl("https://archive.org/details/prelinger?tab=collection").getId());
        assertEquals("https://archive.org/details/prelinger?tab=collection",
                channelLhf.fromId("collection:prelinger").getUrl());
    }

    @Test
    public void testKioskAndSearchUrls() throws ParsingException {
        assertTrue(kioskLhf.acceptUrl("https://archive.org/details/movies?sort=-downloads"));
        assertEquals(InternetArchiveKioskLinkHandlerFactory.KIOSK_RECENT,
                kioskLhf.fromUrl("https://archive.org/details/movies?sort=-publicdate").getId());

        final String searchUrl = searchQhf.fromQuery(
                "charlie chaplin",
                List.of(InternetArchiveSearchQueryHandlerFactory.VIDEOS),
                "").getUrl();
        assertTrue(searchUrl.contains("advancedsearch.php"));
        assertTrue(searchUrl.contains("mediatype"));
        assertTrue(searchUrl.contains("movies"));
    }
}
