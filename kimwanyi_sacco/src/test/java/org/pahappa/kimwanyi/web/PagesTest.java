package org.pahappa.kimwanyi.web;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.parsers.SAXParserFactory;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/** JSF answers with error 500 if a page has an unclosed tag, so check them all. */
class PagesTest {

    static List<Path> pages() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/webapp"))) {
            return files.filter(file -> file.toString().endsWith(".xhtml")).collect(Collectors.toList());
        }
    }

    @ParameterizedTest
    @MethodSource("pages")
    void pageIsWellFormed(Path page) throws Exception {
        // The doctype is removed so that the parser does not download the DTD.
        String markup = Files.readString(page).replaceFirst("(?s)<!DOCTYPE[^>]*>", "").trim();
        assertDoesNotThrow(() -> SAXParserFactory.newInstance().newSAXParser()
                .parse(new InputSource(new StringReader(markup)), new DefaultHandler()));
    }
}
