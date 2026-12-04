package io.github.p3chys.documentationarchi.ui;

import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.util.concurrent.ExecutionException;

import javax.net.ssl.SSLException;

/**
 * What went wrong, in words for the one who reads the message: the common problems with files and connections named
 * plainly, never a Java class name such as {@code java.nio.file.AccessDeniedException: C:\...}. The full exception
 * still goes to Archi's error log where it is logged.
 */
final class Problems {

    private Problems() {
    }

    static String describe(Throwable e) {
        Throwable t = unwrap(e);
        String message = t.getMessage() == null || t.getMessage().isBlank() ? null : t.getMessage().strip();
        if (t instanceof AccessDeniedException) {
            return "Access to " + file((FileSystemException) t) + " is denied. It may be open in another program "
                    + "(a PDF viewer, Excel), read-only, or in a folder you may not write to.";
        }
        if (t instanceof NoSuchFileException) {
            return file((FileSystemException) t) + " does not exist.";
        }
        if (t instanceof FileAlreadyExistsException) {
            return file((FileSystemException) t) + " already exists.";
        }
        if (t instanceof DirectoryNotEmptyException) {
            return file((FileSystemException) t) + " is not empty.";
        }
        if (t instanceof NotDirectoryException) {
            return file((FileSystemException) t) + " is not a folder.";
        }
        if (t instanceof FileSystemException) { // the system's own reason, e.g. "used by another process"
            FileSystemException f = (FileSystemException) t;
            return f.getReason() == null ? "Cannot use " + file(f) + "." : file(f) + ": " + f.getReason();
        }
        if (t instanceof InvalidPathException) {
            InvalidPathException p = (InvalidPathException) t;
            return "\"" + p.getInput() + "\" is not a valid path: " + p.getReason() + ".";
        }
        if (t instanceof UnknownHostException) {
            return "Cannot find the server" + (message == null ? "" : " " + message)
                    + ". Check the address and the network connection.";
        }
        if (t instanceof ConnectException) {
            return "Cannot connect to the server" + (message == null ? "" : " (" + message + ")")
                    + ". Check the address and that you are on the right network.";
        }
        if (t instanceof SocketTimeoutException || t instanceof HttpTimeoutException) {
            return "The server did not answer in time. Try again later.";
        }
        if (t instanceof SSLException) {
            return "The secure connection to the server failed" + (message == null ? "" : ": " + message) + ".";
        }
        if (message != null && !(t instanceof NullPointerException || t instanceof IndexOutOfBoundsException
                || t instanceof ClassCastException)) {
            return message;
        }
        return "An unexpected error (" + t.getClass().getSimpleName() + "). The details are in Archi's log file "
                + "(.metadata/.log in Archi's user folder); please report it.";
    }

    /** The exception that says what happened, not the one that only carries it. */
    private static Throwable unwrap(Throwable e) {
        Throwable t = e;
        while ((t instanceof UncheckedIOException || t instanceof InvocationTargetException
                || t instanceof ExecutionException) && t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

    private static String file(FileSystemException e) {
        return e.getFile() == null ? "A file" : e.getFile();
    }
}
