package org.schabi.newpipe.extractor.services.jworg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.schabi.newpipe.extractor.ServiceList.JwOrg;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.InitNewPipeTest;
import org.schabi.newpipe.extractor.ListExtractor.InfoItemsPage;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.channel.ChannelInfo;
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.kiosk.KioskInfo;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.services.jworg.extractors.JwOrgParsingHelper;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nonnull;

public class JwOrgExtractorsTest {

    private static final String MEDIA_ITEM_JSON = """
            {
              "media": [
                {
                  "languageAgnosticNaturalKey": "pub-jwb-144_1_VIDEO",
                  "type": "video",
                  "primaryCategory": "VODStudio",
                  "title": "JW Broadcasting—December 2026",
                  "description": "Monthly program",
                  "firstPublished": "2026-12-07T16:00:20.435Z",
                  "duration": 5226.847,
                  "tags": ["JWORGExclude", "Month12"],
                  "images": {
                    "wss": {
                      "lg": "https://cms-imgp.jw-cdn.org/img/p/jwb-144/univ/art/jwb-144_univ_wss_01_lg.jpg"
                    }
                  },
                  "files": [
                    {
                      "progressiveDownloadURL": "https://cfp2.jw-cdn.org/a/1_360.mp4",
                      "label": "360p",
                      "mimetype": "video/mp4",
                      "subtitled": false,
                      "subtitles": {
                        "url": "https://cfp2.jw-cdn.org/a/1.vtt"
                      }
                    },
                    {
                      "progressiveDownloadURL": "https://cfp2.jw-cdn.org/a/1_720.mp4",
                      "label": "720p",
                      "mimetype": "video/mp4",
                      "subtitled": false,
                      "subtitles": {
                        "url": "https://cfp2.jw-cdn.org/a/1.vtt"
                      }
                    },
                    {
                      "progressiveDownloadURL": "https://cfp2.jw-cdn.org/a/1_720_sub.mp4",
                      "label": "720p",
                      "mimetype": "video/mp4",
                      "subtitled": true
                    }
                  ]
                }
              ]
            }
            """;

    private static final String CATEGORY_VOD_JSON = """
            {
              "category": {
                "key": "VideoOnDemand",
                "name": "Video Categories",
                "description": "All video categories",
                "subcategories": [
                  {
                    "key": "VODStudio",
                    "name": "JW Broadcasting",
                    "description": "Broadcasting programs",
                    "images": {
                      "sqr": {
                        "lg": "https://cms-imgp.jw-cdn.org/cat_studio.jpg"
                      }
                    },
                    "media": [
                      {
                        "languageAgnosticNaturalKey": "pub-jwb-144_1_VIDEO",
                        "type": "video",
                        "primaryCategory": "VODStudio",
                        "title": "JW Broadcasting—December 2026",
                        "firstPublished": "2026-12-07T16:00:20.435Z",
                        "duration": 5226.847
                      }
                    ]
                  }
                ]
              }
            }
            """;

    private static final String SEARCH_JSON = """
            {
              "results": [
                {
                  "subtype": "videoCategory",
                  "lank": "mc-VODPgmEvtGilead",
                  "title": "Gilead Graduations",
                  "context": "Programs and Events",
                  "image": {
                    "url": "https://b.jw-cdn.org/gilead.png"
                  }
                },
                {
                  "subtype": "video",
                  "lank": "pub-jwb-119_2_VIDEO",
                  "title": "156th Gilead Graduation",
                  "context": "Programs and Events",
                  "duration": "35:45",
                  "image": {
                    "url": "https://b.jw-cdn.org/gilead_vid.jpg"
                  }
                }
              ],
              "pagination": {
                "links": [
                  {
                    "type": "next",
                    "link": "/results/E/videos?sort=rel&offset=12&limit=12&q=gilead"
                  }
                ]
              }
            }
            """;

    @AfterEach
    public void tearDown() {
        JwOrgParsingHelper.clearCachedJwt();
        InitNewPipeTest.initEmpty();
    }

    @Test
    public void testStreamExtraction() throws Exception {
        NewPipe.init(new Downloader() {
            @Override
            public Response execute(@Nonnull final Request request) {
                return new Response(200, "OK", Collections.emptyMap(),
                        MEDIA_ITEM_JSON, request.url());
            }
        });

        final StreamInfo info = StreamInfo.getInfo(
                JwOrg,
                "https://www.jw.org/en/library/videos/#en/mediaitems/VODStudio/pub-jwb-144_1_VIDEO");
        assertEquals("JW Broadcasting—December 2026", info.getName());
        assertEquals(StreamType.VIDEO_STREAM, info.getStreamType());
        assertEquals(5227, info.getDuration());
        assertEquals(List.of("Month12"), info.getTags());
        assertEquals(2, info.getVideoStreams().size());
        assertEquals("https://cfp2.jw-cdn.org/a/1_720.mp4",
                info.getVideoStreams().get(1).getContent());
        assertEquals(1, info.getSubtitles().size());
        assertEquals(MediaFormat.VTT, info.getSubtitles().get(0).getFormat());
    }

    @Test
    public void testCategoryKioskAndSearchWithJwtRetry() throws Exception {
        final AtomicInteger searchCalls = new AtomicInteger(0);
        NewPipe.init(new Downloader() {
            @Override
            public Response execute(@Nonnull final Request request) {
                final String url = request.url();
                if (url.contains("/tokens/jworg.jwt")) {
                    return new Response(200, "OK", Collections.emptyMap(), "fresh-jwt", url);
                }
                if (url.contains("/apis/search/results/")) {
                    if (searchCalls.getAndIncrement() == 0) {
                        return new Response(401, "Unauthorized", Collections.emptyMap(), "", url);
                    }
                    return new Response(200, "OK", Collections.emptyMap(), SEARCH_JSON, url);
                }
                if (url.contains("/apis/mediator/v1/categories/")) {
                    return new Response(200, "OK", Collections.emptyMap(), CATEGORY_VOD_JSON, url);
                }
                return new Response(404, "Not Found", Collections.emptyMap(), "{}", url);
            }
        });

        final ChannelInfo channel = ChannelInfo.getInfo(
                JwOrg, "https://www.jw.org/en/library/videos/#en/home");
        assertEquals("Video Categories", channel.getName());
        final ChannelTabInfo tab = ChannelTabInfo.getInfo(JwOrg, channel.getTabs().get(0));
        assertEquals(2, tab.getRelatedItems().size());

        final KioskInfo kiosk = KioskInfo.getInfo(
                JwOrg, "https://b.jw-cdn.org/apis/mediator/v1/categories/E/VideoOnDemand");
        assertEquals(1, kiosk.getRelatedItems().size());

        final SearchQueryHandler queryHandler = JwOrg.getSearchQHFactory().fromQuery("gilead");
        final SearchInfo search = SearchInfo.getInfo(JwOrg, queryHandler);
        assertEquals(2, search.getRelatedItems().size());
        assertTrue(search.hasNextPage());
        assertEquals(2, searchCalls.get());

        final InfoItemsPage<InfoItem> nextPage = SearchInfo.getMoreItems(
                JwOrg, queryHandler, search.getNextPage());
        assertEquals(2, nextPage.getItems().size());
        final String enVideoUrl = nextPage.getItems().get(1).getUrl();
        assertTrue(enVideoUrl.contains("wtlocale=E"));
        assertFalse(enVideoUrl.contains("wtlocale=null"));

        final InfoItemsPage<InfoItem> esNextPage = SearchInfo.getMoreItems(
                JwOrg,
                queryHandler,
                new Page("https://b.jw-cdn.org/apis/search/results/S/videos"
                        + "?sort=rel&offset=12&limit=12&q=gilead"));
        assertEquals(2, esNextPage.getItems().size());
        assertTrue(esNextPage.getItems().get(0).getUrl().contains("/es/"));
        assertTrue(esNextPage.getItems().get(1).getUrl().contains("wtlocale=S"));
    }
}
