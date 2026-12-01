package io.github.p3chys.documentationarchi.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.UnknownHostException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.InvalidPathException;

import org.junit.jupiter.api.Test;

class ProblemsTest {

    @Test
    void fileProblemsNameTheFileAndNoJavaClass() {
        assertThat(Problems.describe(new AccessDeniedException("C:\\out\\doc.pdf")))
                .startsWith("Access to C:\\out\\doc.pdf is denied.").doesNotContain("Exception");
        assertThat(Problems.describe(new UncheckedIOException(new AccessDeniedException("x.html"))))
                .as("unwrapped").startsWith("Access to x.html");
        assertThat(Problems.describe(new FileSystemException("a.pdf", null, "used by another process")))
                .isEqualTo("a.pdf: used by another process");
        assertThat(Problems.describe(new InvalidPathException("C:\\a<b", "Illegal char <<>")))
                .isEqualTo("\"C:\\a<b\" is not a valid path: Illegal char <<>.");
    }

    @Test
    void connectionProblemsSayWhatToCheck() {
        assertThat(Problems.describe(new UnknownHostException("wiki.example.com")))
                .isEqualTo("Cannot find the server wiki.example.com. Check the address and the network connection.");
    }

    @Test
    void ownMessagesStayAndBugsPointToTheLog() {
        assertThat(Problems.describe(new IOException("Confluence answered 401: wrong user or password")))
                .isEqualTo("Confluence answered 401: wrong user or password");
        assertThat(Problems.describe(new NullPointerException("Cannot invoke \"String.length()\"")))
                .startsWith("An unexpected error (NullPointerException).").contains("log");
    }
}
