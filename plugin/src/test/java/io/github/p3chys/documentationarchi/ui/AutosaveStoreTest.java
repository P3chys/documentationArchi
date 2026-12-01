package io.github.p3chys.documentationarchi.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AutosaveStoreTest {

    @TempDir
    Path dir;

    private AutosaveStore store() {
        return new AutosaveStore(dir.resolve("autosave"));
    }

    @Test
    void backupIsFoundOnlyOnceBothFilesAreWrittenAndDeletesWholly() throws IOException {
        AutosaveStore store = store();
        Path copy = store.modelFile("id-1");
        assertThat(store.find("id-1")).as("no model file yet").isNull();
        Files.writeString(copy, "<model/>");
        assertThat(store.find("id-1")).as("no info yet").isNull();
        Path original = Files.writeString(dir.resolve("Sales.archimate"), "<model/>");
        store.written("id-1", "Sales", original, 42);

        AutosaveStore.Backup backup = store.find("id-1");
        assertThat(backup.name).isEqualTo("Sales");
        assertThat(backup.original).isEqualTo(original.toAbsolutePath());
        assertThat(backup.saved).isEqualTo(42);
        assertThat(store.holds(backup.file)).isTrue();
        assertThat(store.holds(original)).isFalse();
        assertThat(store.all()).hasSize(1);

        Files.createDirectories(copy.resolveSibling("images")); // a model saved with an images folder
        store.delete("id-1");
        assertThat(store.find("id-1")).isNull();
        assertThat(copy.getParent()).doesNotExist();
    }

    @Test
    void backupIsNewerUnlessTheFileWasSavedAfterIt() throws IOException {
        AutosaveStore store = store();
        Path original = Files.writeString(dir.resolve("m.archimate"), "<model/>");
        Files.setLastModifiedTime(original, FileTime.fromMillis(1_000_000));
        Files.writeString(store.modelFile("a"), "<model/>");
        store.written("a", "M", original, 2_000_000);
        assertThat(store.find("a").newerThanOriginal()).isTrue();

        Files.setLastModifiedTime(original, FileTime.fromMillis(3_000_000));
        assertThat(store.find("a").newerThanOriginal()).as("saved after the copy").isFalse();

        Files.delete(original);
        assertThat(store.find("a").newerThanOriginal()).as("file gone").isTrue();
    }

    @Test
    void modelNeverSavedHasNoOriginalAndOddIdsMakeSafeFolders() throws IOException {
        AutosaveStore store = store();
        Files.writeString(store.modelFile("a/b:c"), "<model/>");
        store.written("a/b:c", "New", null, 5);
        AutosaveStore.Backup backup = store.find("a/b:c");
        assertThat(backup.original).isNull();
        assertThat(backup.newerThanOriginal()).isTrue();
        assertThat(backup.id).isEqualTo("a/b:c");
        assertThat(backup.file.getParent().getFileName().toString()).isEqualTo("a_b_c");
    }

    @Test
    void noIdReachesOutsideTheStore() throws IOException {
        AutosaveStore store = store();
        Path outside = Files.writeString(dir.resolve("keep.txt"), "x");
        for (String id : new String[] { "..", ".", "", "../keep.txt", "..\\x" }) {
            assertThat(store.modelFile(id).getParent().getParent()).isEqualTo(dir.resolve("autosave"));
            store.delete(id);
        }
        assertThat(outside).exists();
        assertThat(dir.resolve("autosave")).exists();
    }
}
