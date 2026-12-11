package org.schabi.newpipe.extractor.services.jworg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.InitNewPipeTest;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgCategoryLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgKioskLinkHandlerFactory;
import org.schabi.newpipe.extractor.services.jworg.linkHandler.JwOrgStreamLinkHandlerFactory;

public class JwOrgLinkHandlerTest {

    private static JwOrgStreamLinkHandlerFactory streamLhf;
    private static JwOrgCategoryLinkHandlerFactory categoryLhf;
    private static JwOrgKioskLinkHandlerFactory kioskLhf;

    @BeforeAll
    public static void setUp() {
        InitNewPipeTest.initEmpty();
        streamLhf = JwOrgStreamLinkHandlerFactory.getInstance();
        categoryLhf = JwOrgCategoryLinkHandlerFactory.getInstance();
        kioskLhf = JwOrgKioskLinkHandlerFactory.getInstance();
    }

    @Test
    public void testStreamUrls() throws ParsingException {
        final String webUrl =
                "https://www.jw.org/en/library/videos/#en/mediaitems/VODStudio/pub-jwb-144_1_VIDEO";
        assertTrue(streamLhf.acceptUrl(webUrl));
        assertEquals("E:pub-jwb-144_1_VIDEO", streamLhf.fromUrl(webUrl).getId());

        final String finderUrl =
                "https://www.jw.org/finder?lank=pub-jwb_201910_8_VIDEO&wtlocale=S";
        assertTrue(streamLhf.acceptUrl(finderUrl));
        assertEquals("S:pub-jwb_201910_8_VIDEO", streamLhf.fromUrl(finderUrl).getId());

        assertFalse(streamLhf.acceptUrl("https://www.jw.org/en/library/videos/#en/home"));
        assertFalse(streamLhf.acceptUrl(
                "https://www.jw.org/en/library/videos/#en/categories/VODStudio"));
    }

    @Test
    public void testCategoryUrls() throws ParsingException {
        assertTrue(categoryLhf.acceptUrl("https://www.jw.org/en/library/videos/#en/home"));
        assertEquals("E:VideoOnDemand",
                categoryLhf.fromUrl("https://www.jw.org/en/library/videos/#en/home").getId());

        assertTrue(categoryLhf.acceptUrl(
                "https://www.jw.org/es/library/videos/#es/categories/VODStudio"));
        assertEquals("S:VODStudio",
                categoryLhf.fromUrl(
                        "https://www.jw.org/es/library/videos/#es/categories/VODStudio").getId());

        assertFalse(categoryLhf.acceptUrl(
                "https://www.jw.org/en/library/videos/#en/mediaitems/VODStudio/pub-jwb-144_1_VIDEO"));
    }

    @Test
    public void testKioskUrls() throws ParsingException {
        assertEquals(JwOrgKioskLinkHandlerFactory.KIOSK_CATEGORIES,
                kioskLhf.fromId(JwOrgKioskLinkHandlerFactory.KIOSK_CATEGORIES).getId());
        assertEquals(JwOrgKioskLinkHandlerFactory.KIOSK_FEATURED,
                kioskLhf.fromId(JwOrgKioskLinkHandlerFactory.KIOSK_FEATURED).getId());
        assertEquals(JwOrgKioskLinkHandlerFactory.KIOSK_RECENT,
                kioskLhf.fromId(JwOrgKioskLinkHandlerFactory.KIOSK_RECENT).getId());
    }
}
