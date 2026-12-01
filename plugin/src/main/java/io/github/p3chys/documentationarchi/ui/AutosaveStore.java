package io.github.p3chys.documentationarchi.ui;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * The backup copies {@link Autosave} keeps of models with unsaved changes: a folder per model (by its id) holding the
 * copy and what it is a copy of. Nothing here touches a model's own file.
 */
final class AutosaveStore {

    static final String MODEL = "model.archimate";
    private static final String INFO = "autosave.properties";

    /** A backup: the model it copies and when it was written. */
    static final class Backup {
        final String id;
        final String name;
        /** The model's own file; null for a model that was never saved. */
        final Path original;
        final long saved;
        final Path file;

        Backup(String id, String name, Path original, long saved, Path file) {
            this.id = id;
            this.name = name;
            this.original = original;
            this.saved = saved;
            this.file = file;
        }

        /**
         * Whether it holds changes its model's file lacks: written after the file was, or the file is gone (or there
         * never was one).
         */
        boolean newerThanOriginal() {
            try {
                return original == null || !Files.exists(original)
                        || saved > Files.getLastModifiedTime(original).toMillis();
            } catch (IOException e) {
                return true;
            }
        }
    }

    private final Path folder;

    AutosaveStore(Path folder) {
        this.folder = folder;
    }

    /** Where the copy of the model with this id is written; its folder is made. */
    Path modelFile(String id) throws IOException {
        Path dir = dir(id);
        Files.createDirectories(dir);
        return dir.resolve(MODEL);
    }

    /** Notes that the copy of the model was just written. */
    void written(String id, String name, Path original, long time) throws IOException {
        Properties info = new Properties();
        info.setProperty("id", id);
        info.setProperty("name", name == null ? "" : name);
        info.setProperty("original", original == null ? "" : original.toAbsolutePath().toString());
        info.setProperty("saved", Long.toString(time));
        try (Writer out = Files.newBufferedWriter(dir(id).resolve(INFO), StandardCharsets.UTF_8)) {
            info.store(out, "Autosave of a model with unsaved changes");
        }
    }

    /** @return null when there is no complete backup of the model */
    Backup find(String id) {
        return read(dir(id));
    }

    /** Every complete backup, oldest first. */
    List<Backup> all() {
        List<Backup> backups = new ArrayList<>();
        if (!Files.isDirectory(folder)) {
            return backups;
        }
        try (DirectoryStream<Path> dirs = Files.newDirectoryStream(folder, Files::isDirectory)) {
            for (Path dir : dirs) {
                Backup backup = read(dir);
                if (backup != null) {
                    backups.add(backup);
                }
            }
        } catch (IOException e) {
            // no backups to offer
        }
        backups.sort(Comparator.comparingLong(b -> b.saved));
        return backups;
    }

    /** Removes the backup of the model, if there is one. */
    void delete(String id) {
        Path dir = dir(id);
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> files = Files.walk(dir)) {
            files.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (IOException | UncheckedIOException e) {
            // left behind: offered again, and deleted the next time
        }
    }

    /** Whether the file is one of the backups, not a model of its own. */
    boolean holds(Path file) {
        return file != null && file.toAbsolutePath().normalize().startsWith(folder.toAbsolutePath().normalize());
    }

    private static Backup read(Path dir) {
        Path info = dir.resolve(INFO);
        Path model = dir.resolve(MODEL);
        if (!Files.isRegularFile(info) || !Files.isRegularFile(model)) {
            return null;
        }
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(info, StandardCharsets.UTF_8)) {
            p.load(in);
            String original = p.getProperty("original", "");
            return new Backup(p.getProperty("id", dir.getFileName().toString()), p.getProperty("name", ""),
                    original.isEmpty() ? null : Path.of(original), Long.parseLong(p.getProperty("saved", "0")), model);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * A model id as a folder name: Archi's ids are already safe, an imported model's may not be. Dots go too, so
     * that no id ("..") names a folder outside this one.
     */
    static String safe(String id) {
        String name = id == null ? "" : id.replaceAll("[^A-Za-z0-9_-]", "_");
        return name.isEmpty() ? "_" : name;
    }

    /** The folder of the model's backup, always directly inside this store's folder. */
    private Path dir(String id) {
        Path dir = folder.resolve(safe(id)).normalize();
        if (!folder.normalize().equals(dir.getParent())) {
            throw new IllegalArgumentException("Not a model id: " + id);
        }
        return dir;
    }
}
