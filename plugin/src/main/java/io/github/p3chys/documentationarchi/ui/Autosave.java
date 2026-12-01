package io.github.p3chys.documentationarchi.ui;

import java.beans.PropertyChangeEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.DateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.PlatformUI;

import com.archimatetool.editor.model.IArchiveManager;
import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateModel;

/**
 * Local autosave: every few minutes ({@link Prefs#autosaveMinutes}) a copy of each open model with unsaved changes is
 * written to Archi's own folder ({@link AutosaveStore}); the model's file is never touched. Saving or closing the
 * model deletes its copy. A copy still there when the model opens again holds changes that were lost – Archi crashed
 * or was closed without saving – and is offered back: restored, the model has them as unsaved changes, so its file
 * changes only when it is saved.
 */
public class Autosave implements IStartup {

    /** How often to look again while autosave is off. */
    private static final int IDLE = 60_000;

    private static AutosaveStore store;
    /** The undo command each model had at its last copy: nothing changed since when it still has it. */
    private static final Map<IArchimateModel, Object> copied = new WeakHashMap<>();
    /** Ids of the copies already offered in this session, so "Not Now" is not asked again at once. */
    private static final Set<String> offered = new HashSet<>();
    private static boolean restoring;

    @Override
    public void earlyStartup() {
        Display display = PlatformUI.getWorkbench().getDisplay();
        display.asyncExec(() -> {
            store = new AutosaveStore(Activator.get().getStateLocation().toFile().toPath().resolve("autosave"));
            IEditorModelManager.INSTANCE.addPropertyChangeListener(Autosave::modelEvent);
            offerAll();
            schedule(display);
        });
    }

    private static void schedule(Display display) {
        int minutes = Prefs.autosaveMinutes();
        display.timerExec(minutes > 0 ? minutes * 60_000 : IDLE, () -> {
            if (Prefs.autosaveMinutes() > 0) {
                IEditorModelManager.INSTANCE.getModels().forEach(Autosave::copyIfChanged);
            }
            schedule(display);
        });
    }

    private static void modelEvent(PropertyChangeEvent event) {
        if (store == null || restoring || !(event.getNewValue() instanceof IArchimateModel)) {
            return;
        }
        IArchimateModel model = (IArchimateModel) event.getNewValue();
        switch (event.getPropertyName()) {
            case IEditorModelManager.PROPERTY_MODEL_SAVED:
            case IEditorModelManager.PROPERTY_MODEL_REMOVED: // closed: saved, or the changes were not wanted
                copied.remove(model);
                store.delete(model.getId());
                break;
            case IEditorModelManager.PROPERTY_MODEL_LOADED:
            case IEditorModelManager.PROPERTY_MODEL_OPENED:
                Display.getDefault().asyncExec(() -> offer(model));
                break;
            default:
        }
    }

    /** Writes a copy of the model if it has unsaved changes it had not at its last copy. */
    private static void copyIfChanged(IArchimateModel model) {
        CommandStack stack = (CommandStack) model.getAdapter(CommandStack.class);
        if (stack == null || !IEditorModelManager.INSTANCE.isModelDirty(model)
                || store.holds(model.getFile() == null ? null : model.getFile().toPath())) {
            return;
        }
        Object last = stack.getUndoCommand();
        if (copied.containsKey(model) && copied.get(model) == last) {
            return;
        }
        copied.put(model, last);
        // copied here, in the UI thread, so no change comes half-way; written in the background
        IArchimateModel copy = EcoreUtil.copy(model);
        IArchiveManager archive = (IArchiveManager) model.getAdapter(IArchiveManager.class);
        IArchiveManager copyArchive = archive != null ? archive.clone(copy) : IArchiveManager.FACTORY.createArchiveManager(copy);
        copy.setAdapter(IArchiveManager.class, copyArchive);
        String id = model.getId();
        String name = model.getName();
        Path original = model.getFile() == null ? null : model.getFile().toPath();
        Job.create("Autosave of " + name, monitor -> {
            try {
                Path file = store.modelFile(id);
                copy.setFile(file.toFile());
                copyArchive.saveModel();
                store.written(id, name, original, System.currentTimeMillis());
            } catch (IOException | RuntimeException e) {
                Activator.log("The autosave of " + name + " failed", e);
            } finally {
                copyArchive.dispose();
            }
            return Status.OK_STATUS;
        }).schedule();
    }

    /** At start: the copies of models that are not open, such as one never saved; open ones are offered as they open. */
    private static void offerAll() {
        for (AutosaveStore.Backup backup : store.all()) {
            IArchimateModel open = IEditorModelManager.INSTANCE.getModels().stream()
                    .filter(m -> backup.id.equals(m.getId())).findFirst().orElse(null);
            if (open != null) {
                offer(open);
            } else {
                offer(null, backup);
            }
        }
    }

    private static void offer(IArchimateModel model) {
        if (store == null || model.getFile() == null || store.holds(model.getFile().toPath())
                || IEditorModelManager.INSTANCE.isModelDirty(model)) {
            return;
        }
        AutosaveStore.Backup backup = store.find(model.getId());
        if (backup != null) {
            offer(model, backup);
        }
    }

    /** @param model the model as it opened from its file; null when it is not open */
    private static void offer(IArchimateModel model, AutosaveStore.Backup backup) {
        if (!backup.newerThanOriginal()) { // saved after the copy was written: nothing lost
            store.delete(backup.id);
            return;
        }
        if (!offered.add(backup.id)) {
            return;
        }
        String when = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(backup.saved));
        String name = backup.name.isBlank() ? "(no name)" : backup.name;
        String where = backup.original == null ? "It was never saved to a file."
                : "Its file " + backup.original + " does not have them; it stays as it is until you save.";
        Shell shell = Display.getDefault().getActiveShell();
        int choice = new MessageDialog(shell, "Autosave", null, "The model \"" + name + "\" has changes that were "
                + "not saved, autosaved " + when + ": Archi closed, or crashed, before they were saved. " + where
                + "\n\nRestore them as unsaved changes of the model?", MessageDialog.QUESTION, 0,
                "&Restore", "&Discard", "&Not Now").open();
        if (choice == 1) {
            store.delete(backup.id);
        } else if (choice == 0) {
            try {
                restore(model, backup);
            } catch (IOException | RuntimeException e) {
                Activator.log("Restoring the autosave of " + name + " failed", e);
                MessageDialog.openError(shell, "Autosave", "The autosaved changes could not be restored. "
                        + Problems.describe(e) + "\n\nThe copy is kept in " + backup.file.getParent() + ".");
            }
        }
    }

    /**
     * Opens the copy in place of the model, as the model with unsaved changes: its file is the model's, and Archi asks
     * to save it when it closes.
     */
    private static void restore(IArchimateModel model, AutosaveStore.Backup backup) throws IOException {
        Path working = Files.createTempFile("documentationarchi-restore", ".archimate");
        Files.copy(backup.file, working, StandardCopyOption.REPLACE_EXISTING);
        File original = backup.original == null ? null : backup.original.toFile();
        restoring = true;
        try {
            if (model != null && !IEditorModelManager.INSTANCE.closeModel(model)) {
                return; // closing was cancelled
            }
            IArchimateModel restored = IEditorModelManager.INSTANCE.load(working.toFile());
            IEditorModelManager.INSTANCE.openModel(restored); // reads its images from the copy
            restored.setFile(original);
            ModelCommands.execute(restored, new Command("Restore Autosave") {
                // changes nothing itself: makes the model one with unsaved changes, which it is
            });
            store.delete(backup.id);
        } finally {
            restoring = false;
            Files.deleteIfExists(working);
        }
    }
}
