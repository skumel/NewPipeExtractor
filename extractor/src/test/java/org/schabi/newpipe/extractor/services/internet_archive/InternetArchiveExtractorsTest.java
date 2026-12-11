package org.schabi.newpipe.extractor.services.internet_archive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.schabi.newpipe.extractor.ServiceList.InternetArchive;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.schabi.newpipe.extractor.InitNewPipeTest;
import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.channel.ChannelInfo;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.kiosk.KioskInfo;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.Nonnull;

public class InternetArchiveExtractorsTest {

    private static final String TRIP_DOWN_METADATA = """
            {
              "server": "dn600307.us.archive.org",
              "dir": "/0/items/TripDown1905",
              "metadata": {
                "identifier": "TripDown1905",
                "title": "[Trip Down Market Street Before the Fire, A]",
                "creator": ["Miles Brothers", "Prelinger"],
                "mediatype": "movies",
                "collection": "prelinger",
                "description": "<p>Market Street 1906</p>",
                "subject": "San Francisco; Cable cars",
                "publicdate": "2002-07-16 00:00:00",
                "runtime": "13:52"
              },
              "files": [
                {
                  "name": "TripDown1905_512kb.mp4",
                  "format": "512Kb MPEG4",
                  "length": "832.8",
                  "height": "240"
                },
                {
                  "name": "TripDown1905_audio.mp3",
                  "format": "VBR MP3"
                },
                {
                  "name": "TripDown1905.es.srt",
                  "format": "SubRip"
                },
                {
                  "name": "TripDown1905_meta.xml",
                  "format": "Metadata"
                }
              ]
            }
            """;

    private static final String DARK_ITEM_METADATA = """
            {
              "is_dark": true,
              "metadata": null
            }
            """;

    private static final String SEARCH_RESPONSE = """
            {
              "response": {
                "numFound": 42,
                "start": 0,
                "docs": [
                  {
                    "identifier": "TripDown1905",
                    "title": "[Trip Down Market Street Before the Fire, A]",
                    "creator": "Miles Brothers",
                    "downloads": 12345,
                    "publicdate": "2002-07-16T00:00:00Z",
                    "mediatype": "movies"
                  },
                  {
                    "identifier": "prelinger",
                    "title": "Prelinger Archives",
                    "description": "Historical ephemeral films",
                    "mediatype": "collection"
                  }
                ]
              }
            }
            """;

    private static final String COLLECTION_METADATA = """
            {
              "metadata": {
                "identifier": "prelinger",
                "title": "Prelinger Archives",
                "description": "Historical ephemeral films"
              }
            }
            """;

    @AfterEach
    public void tearDown() {
        InitNewPipeTest.initEmpty();
    }

    @Test
    public void testStreamExtraction() throws Exception {
        NewPipe.init(stubDownloader(Map.of(
                "archive.org/metadata/TripDown1905", TRIP_DOWN_METADATA,
                "archive.org/metadata/dark_item", DARK_ITEM_METADATA
        )));

        final StreamInfo info = StreamInfo.getInfo(
                InternetArchive, "https://archive.org/details/TripDown1905");
        assertEquals("[Trip Down Market Street Before the Fire, A]", info.getName());
        assertEquals(StreamType.VIDEO_STREAM, info.getStreamType());
        assertEquals("Miles Brothers", info.getUploaderName());
        assertEquals("https://archive.org/details/prelinger?tab=collection",
                info.getUploaderUrl());
        assertEquals(833, info.getDuration());
        assertEquals(List.of("San Francisco", "Cable cars"), info.getTags());
        assertEquals(1, info.getVideoStreams().size());
        assertEquals("240p", info.getVideoStreams().get(0).getResolution());
        assertEquals("https://dn600307.us.archive.org/0/items/TripDown1905/TripDown1905_512kb.mp4",
                info.getVideoStreams().get(0).getContent());
        assertEquals(1, info.getAudioStreams().size());
        assertEquals(MediaFormat.MP3, info.getAudioStreams().get(0).getFormat());
        assertEquals(1, info.getSubtitles().size());
        assertEquals("es", info.getSubtitles().get(0).getLanguageTag());

        assertThrows(ContentNotAvailableException.class, () ->
                StreamInfo.getInfo(InternetArchive, "https://archive.org/details/dark_item"));
    }

    @Test
    public void testSearchKioskAndChannelExtraction() throws Exception {
        NewPipe.init(stubDownloader(Map.of(
                "archive.org/advancedsearch.php", SEARCH_RESPONSE,
                "archive.org/metadata/prelinger", COLLECTION_METADATA
        )));

        final SearchInfo search = SearchInfo.getInfo(
                InternetArchive,
                InternetArchive.getSearchQHFactory().fromQuery("market street"));
        assertEquals(2, search.getRelatedItems().size());
        assertTrue(search.hasNextPage());

        final KioskInfo kiosk = KioskInfo.getInfo(
                InternetArchive, "https://archive.org/details/movies?sort=-downloads");
        assertFalse(kiosk.getRelatedItems().isEmpty());
        assertNotNull(kiosk.getNextPage());

        final ChannelInfo channel = ChannelInfo.getInfo(
                InternetArchive, "https://archive.org/details/prelinger?tab=collection");
        assertEquals("Prelinger Archives", channel.getName());
        assertEquals(1, channel.getTabs().size());
    }

    private static Downloader stubDownloader(final Map<String, String> fixtures) {
        return new Downloader() {
            @Override
            public Response execute(@Nonnull final Request request) {
                for (final Map.Entry<String, String> entry : fixtures.entrySet()) {
                    if (request.url().contains(entry.getKey())) {
                        return new Response(200, "OK", Collections.emptyMap(),
                                entry.getValue(), request.url());
                    }
                }
                return new Response(404, "Not Found", Collections.emptyMap(), "{}", request.url());
            }
        };
    }
}
