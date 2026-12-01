package io.github.p3chys.documentationarchi.ui;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.gef.EditPart;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.resource.ResourceLocator;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.LocationAdapter;
import org.eclipse.swt.browser.LocationEvent;
import org.eclipse.swt.browser.ProgressAdapter;
import org.eclipse.swt.browser.ProgressEvent;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.ViewPart;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.editor.ui.IArchiImages;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.util.ArchimateModelUtils;

import io.github.p3chys.documentationarchi.doc.Assets;
import io.github.p3chys.documentationarchi.doc.Doc;
import io.github.p3chys.documentationarchi.doc.DocPage;
import io.github.p3chys.documentationarchi.render.Preview;
import io.github.p3chys.documentationarchi.text.KeywordRules;

/**
 * "Documentation Preview": the selected element, relationship or view as the HTML export shows it, read and rendered
 * the same way, kept up to date while the model changes. It only reads: the model is never changed and no export is
 * noted for the model tree marks. The page goes through a file, which every browser SWT uses can show at any size
 * and with the model's assets, and scripts stay off. Its toolbar refreshes it and turns following the selection off,
 * which keeps it on what it shows while you select elsewhere; it still follows changes of what it shows.
 */
public final class PreviewView extends ViewPart {

    public static final String ID = "io.github.p3chys.documentationarchi.preview";
    /** How long the model must stay unchanged before the preview follows: typing a description is many changes. */
    private static final int DELAY = 500;
    private static final String FOLLOWING = "following";

    private Browser browser;
    private EObject target;
    /** The view the target was picked on, whose page describes what it shows; null when picked elsewhere. */
    private IDiagramModel context;
    private IArchimateModel model;
    /** Changed while the view was hidden: shown again when it comes back. */
    private boolean stale;
    private Path folder;
    private Path page;
    private int pages;
    /** The control that had the focus before a page was loaded, which keeps it. */
    private Control focus;
    /** The real files of the assets the page shows or links to: the only files a click opens. */
    private Set<Path> assets = Set.of();
    /** Whether it shows what is selected elsewhere; when not, only "Show in Preview" and its links change it. */
    private boolean following = true;
    private final PictureCache pictures = new PictureCache(ViewImages::render);
    private final Runnable refresh = this::refresh;

    private final ISelectionListener selections = (part, selection) -> {
        if (part != this && following) {
            select(selection);
        }
    };

    private final PropertyChangeListener changes = this::modelEvent;

    private final IPartListener2 visibility = new IPartListener2() {
        @Override
        public void partVisible(IWorkbenchPartReference ref) {
            if (ref.getPart(false) == PreviewView.this && stale) {
                refresh();
            }
        }
    };

    @Override
    public void init(IViewSite site, IMemento memento) throws PartInitException {
        super.init(site, memento);
        Boolean saved = memento == null ? null : memento.getBoolean(FOLLOWING);
        following = saved == null || saved;
    }

    @Override
    public void saveState(IMemento memento) {
        super.saveState(memento);
        memento.putBoolean(FOLLOWING, following);
    }

    @Override
    public void createPartControl(Composite parent) {
        try {
            browser = new Browser(parent, SWT.NONE);
        } catch (SWTError e) {
            Label label = new Label(parent, SWT.WRAP);
            label.setText("The preview needs a web browser, and none is available: " + e.getMessage());
            return;
        }
        browser.setJavascriptEnabled(false);
        browser.addLocationListener(new LocationAdapter() {
            @Override
            public void changing(LocationEvent event) {
                follow(event);
            }
        });
        browser.addProgressListener(new ProgressAdapter() {
            @Override
            public void completed(ProgressEvent event) {
                keepFocus();
            }
        });
        toolbar(getViewSite().getActionBars().getToolBarManager());
        getSite().getPage().addPostSelectionListener(selections);
        getSite().getPage().addPartListener(visibility);
        IEditorModelManager.INSTANCE.addPropertyChangeListener(changes);
        select(getSite().getPage().getSelection());
        if (target == null) {
            refresh();
        }
    }

    private void toolbar(IToolBarManager toolbar) {
        Action follow = new Action("Follow Selection", IAction.AS_CHECK_BOX) {
            @Override
            public void run() {
                following = isChecked();
                if (following) {
                    select(getSite().getPage().getSelection());
                }
            }
        };
        follow.setToolTipText("Show what is selected in the model tree or a view; off, the preview stays on what it "
                + "shows (Show in Preview and its links still change it)");
        follow.setImageDescriptor(IArchiImages.ImageFactory.getImageDescriptor(IArchiImages.ICON_LINKED));
        follow.setChecked(following);
        Action again = new Action("Refresh") {
            @Override
            public void run() {
                pictures.clear(); // the pictures too, in case a view's picture missed a change
                Display.getDefault().timerExec(-1, refresh);
                refresh();
            }
        };
        again.setToolTipText("Read and show it again, with the pictures redrawn and the formatting rules read anew");
        ResourceLocator.imageDescriptorFromBundle("org.eclipse.ui.browser", "icons/elcl16/nav_refresh.png")
                .ifPresent(again::setImageDescriptor);
        toolbar.add(again);
        toolbar.add(follow);
    }

    @Override
    public void setFocus() {
        if (browser != null) {
            browser.setFocus();
        }
    }

    @Override
    public void dispose() {
        IEditorModelManager.INSTANCE.removePropertyChangeListener(changes);
        getSite().getPage().removePostSelectionListener(selections);
        getSite().getPage().removePartListener(visibility);
        Display.getDefault().timerExec(-1, refresh);
        deleteFiles(null);
        if (folder != null) {
            try {
                Files.deleteIfExists(folder);
            } catch (IOException e) {
                // a temporary folder; the system clears it eventually
            }
        }
        super.dispose();
    }

    /**
     * Shows the object now; "Show in Documentation Preview" and links in the preview come here.
     *
     * @param on the view it was picked on, see {@link PreviewTarget#context}; null for none
     */
    void show(EObject object, IDiagramModel on) {
        if (object == null || object == target && on == context) {
            return;
        }
        target = object;
        context = on;
        model = PreviewTarget.model(object);
        Display.getDefault().timerExec(-1, refresh);
        refresh();
    }

    private void select(ISelection selection) {
        if (selection instanceof IStructuredSelection && !selection.isEmpty()) {
            Object first = ((IStructuredSelection) selection).getFirstElement();
            Object selected = first instanceof EditPart ? ((EditPart) first).getModel() : first;
            show(PreviewTarget.of(selected), PreviewTarget.context(selected));
        }
    }

    private void modelEvent(PropertyChangeEvent event) {
        if (Display.getCurrent() == null) {
            Display.getDefault().asyncExec(() -> modelEvent(event));
            return;
        }
        if (browser == null || browser.isDisposed() || model == null) {
            return;
        }
        String property = event.getPropertyName();
        if (IEditorModelManager.PROPERTY_MODEL_REMOVED.equals(property) && event.getNewValue() == model) {
            target = null; // closed
            context = null;
            model = null;
            refresh();
        } else if (IEditorModelManager.PROPERTY_ECORE_EVENT.equals(property) && event.getNewValue() instanceof Notification
                && PreviewTarget.affects((Notification) event.getNewValue(), model)) {
            // again only once the changes stop: each one starts the wait anew
            Display.getCurrent().timerExec(DELAY, refresh);
        }
    }

    private void refresh() {
        if (browser == null || browser.isDisposed()) {
            return;
        }
        if (!getSite().getPage().isPartVisible(this)) {
            stale = true;
            return;
        }
        stale = false;
        String html;
        try {
            html = render();
        } catch (IllegalArgumentException e) { // formatting rules that are not valid: the message names file and line
            html = Preview.message(e.getMessage());
        } catch (IOException | RuntimeException e) {
            Activator.log("The documentation preview failed", e);
            html = Preview.message("The preview failed. " + Problems.describe(e));
        }
        try {
            load(html);
        } catch (IOException e) {
            Activator.log("The documentation preview could not be written", e);
        }
    }

    private String render() throws IOException {
        IArchimateModel of = target == null ? null : PreviewTarget.model(target);
        if (of == null) {
            return PreviewTarget.html(target, null, null, null, null);
        }
        model = of;
        KeywordRules rules = ProjectRules.resolve(of, null, Prefs::rules);
        IDiagramModel view = PreviewTarget.view(target);
        // what an export of the whole model gives, with what the view it was picked on shows described on its page,
        // as an export of that view has it; of the pictures only the one shown is needed
        ModelReader.Selection selection = ModelReader.Selection.of(List.of(of))
                .describingOn(context != null && context.getArchimateModel() == of ? context : null);
        Doc doc = ModelReader.read(selection, (v, p) -> {
            if (v == view) {
                pictures.fill(v, p);
            }
        }, new ArrayList<>(), rules, selection.exclusion(rules)); // with the project's rules: its assets folder
        List<IOException> failed = new ArrayList<>();
        Set<Assets.Asset> used = new HashSet<>();
        String html = PreviewTarget.html(target, doc, rules, p -> {
            try {
                return picture(p);
            } catch (IOException e) {
                failed.add(e);
                return null;
            }
        }, used);
        if (!failed.isEmpty()) {
            throw failed.get(0);
        }
        assets = used.stream().map(a -> a.file).collect(Collectors.toSet()); // real paths, see Assets
        return html;
    }

    /** Writes the picture under a name of its own, so the browser never shows one it kept from before. */
    private String picture(DocPage p) throws IOException {
        byte[] png = p.image.bytes();
        String name = "picture-" + Integer.toHexString(Arrays.hashCode(png)) + ".png";
        Path file = folder().resolve(name);
        if (!Files.exists(file)) {
            deleteFiles("picture-");
            Files.write(file, png);
        }
        return name;
    }

    private void load(String html) throws IOException {
        Path previous = page;
        page = folder().resolve("preview-" + ++pages + ".html");
        Files.writeString(page, html, StandardCharsets.UTF_8);
        if (previous != null) {
            Files.deleteIfExists(previous);
        }
        Control focused = browser.getDisplay().getFocusControl();
        focus = focused == browser ? null : focused;
        browser.setUrl(page.toUri().toString());
    }

    /** Some browsers take the focus when they load a page; the one typing a description keeps it. */
    private void keepFocus() {
        Control had = focus;
        focus = null;
        if (had != null && !had.isDisposed() && browser.getDisplay().getFocusControl() != had
                && (browser.isFocusControl() || browser.getDisplay().getFocusControl() == null)) {
            had.setFocus();
        }
    }

    private void follow(LocationEvent event) {
        switch (PreviewLinks.decide(event.location, page, assets)) {
            case LOAD:
                return;
            case SHOW:
                event.doit = false;
                Object found = model == null ? null : ArchimateModelUtils.getObjectByID(model, Preview.target(event.location));
                if (found instanceof EObject) {
                    // a view is its own context; an element stays on the view the preview was on
                    IDiagramModel on = PreviewTarget.context(found);
                    show((EObject) found, on != null ? on : context);
                }
                return;
            case OPEN:
                event.doit = false;
                Path file = PreviewLinks.file(event.location);
                Path asset = file == null ? null : PreviewLinks.asset(file, assets);
                if (file == null || asset != null) { // checked again: decide() said yes for the same file
                    Program.launch(asset != null ? asset.toString() : event.location);
                }
                return;
            default:
                event.doit = false;
        }
    }

    private Path folder() throws IOException {
        if (folder == null) {
            folder = Files.createTempDirectory("documentationarchi-preview");
        }
        return folder;
    }

    /** @param prefix of the files to delete, null for all */
    private void deleteFiles(String prefix) {
        if (folder == null) {
            return;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                if (prefix == null || file.getFileName().toString().startsWith(prefix)) {
                    Files.deleteIfExists(file);
                }
            }
        } catch (IOException e) {
            // a temporary folder; the system clears it eventually
        }
    }
}
