package io.github.p3chys.documentationarchi.ui;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.eclipse.jface.preference.IPreferenceStore;

import io.github.p3chys.documentationarchi.confluence.Confluence;
import io.github.p3chys.documentationarchi.render.Exporter.Format;
import io.github.p3chys.documentationarchi.text.KeywordRules;

/** Settings, kept in Archi's preferences. */
final class Prefs {

    private static final String KEYWORDS = "keywords";
    private static final String FOLDER = "folder";
    private static final String FORMAT = "format.";
    private static final String MARKS = "marks";
    private static final String IGNORE_LAYOUT = "marks.ignoreLayout";
    private static final String SHOW_VIEWS = "entry.views";
    private static final String SHOW_WORK_PACKAGES = "entry.workPackages";
    private static final String TICKET_EXAMPLE = "ticket.example";
    private static final String AUTOSAVE = "autosave.minutes";
    /** The ticket the dialogs name as an example of a work package, unless the settings name another. */
    static final String DEFAULT_TICKET_EXAMPLE = "RBWDP-20025";
    private static final String CONFLUENCE_URL = "confluence.url";
    private static final String CONFLUENCE_USER = "confluence.user";
    private static final String CONFLUENCE_SPACE = "confluence.space";
    private static final String CONFLUENCE_PARENT = "confluence.parent";
    private static final String CONFLUENCE_PATH = "confluence.path";
    private static final String CONFLUENCE_SPACES = "confluence.spaces";
    private static final int RECENT_SPACES = 10;

    private Prefs() {
    }

    private static IPreferenceStore store() {
        IPreferenceStore store = Activator.get().getPreferenceStore();
        store.setDefault(KEYWORDS, KeywordRules.DEFAULTS);
        store.setDefault(FOLDER, System.getProperty("user.home"));
        store.setDefault(MARKS, true);
        store.setDefault(SHOW_VIEWS, true);
        store.setDefault(SHOW_WORK_PACKAGES, true);
        store.setDefault(AUTOSAVE, 5);
        for (Format format : Format.values()) {
            store.setDefault(FORMAT + format.name().toLowerCase(Locale.ROOT), Format.defaults().contains(format));
        }
        return store;
    }

    static String keywords() {
        return store().getString(KEYWORDS);
    }

    static String defaultKeywords() {
        return store().getDefaultString(KEYWORDS);
    }

    static void keywords(String text) {
        store().setValue(KEYWORDS, text);
    }

    static KeywordRules rules() {
        return KeywordRules.parse(keywords());
    }

    static String folder() {
        return store().getString(FOLDER);
    }

    static void folder(String folder) {
        store().setValue(FOLDER, folder);
    }

    /** Whether the model tree marks what no export shows yet ({@link ExportMarks}). */
    static boolean marks() {
        return store().getBoolean(MARKS);
    }

    static void marks(boolean show) {
        store().setValue(MARKS, show);
    }

    /** Whether the model tree leaves out objects of which only the layout changed since their export. */
    static boolean ignoreLayout() {
        return store().getBoolean(IGNORE_LAYOUT);
    }

    static void ignoreLayout(boolean ignore) {
        store().setValue(IGNORE_LAYOUT, ignore);
    }

    /** Whether an element's description says which views show it ("Views: ..."). */
    static boolean showViews() {
        return store().getBoolean(SHOW_VIEWS);
    }

    static void showViews(boolean show) {
        store().setValue(SHOW_VIEWS, show);
    }

    /** Whether an element's description says which work packages change it ("Work packages: ..."). */
    static boolean showWorkPackages() {
        return store().getBoolean(SHOW_WORK_PACKAGES);
    }

    static void showWorkPackages(boolean show) {
        store().setValue(SHOW_WORK_PACKAGES, show);
    }

    /** How often {@link Autosave} copies models with unsaved changes, in minutes; 0 for never. */
    static int autosaveMinutes() {
        return Math.max(0, store().getInt(AUTOSAVE));
    }

    static void autosaveMinutes(int minutes) {
        store().setValue(AUTOSAVE, Math.max(0, minutes));
    }

    /** A ticket key of your Jira that the dialogs show as an example of a work package's name. */
    static String ticketExample() {
        String example = store().getString(TICKET_EXAMPLE).strip();
        return example.isEmpty() ? DEFAULT_TICKET_EXAMPLE : example;
    }

    /** @param example empty for the default */
    static void ticketExample(String example) {
        store().setValue(TICKET_EXAMPLE, example.strip());
    }

    /**
     * The rules of an export with what these preferences leave out of every element's description, whichever rules
     * file the export uses: they are this computer's choice. Outside Archi (in tests) the rules as they are.
     */
    static KeywordRules applied(KeywordRules rules) {
        if (org.osgi.framework.FrameworkUtil.getBundle(Prefs.class) == null) {
            return rules;
        }
        KeywordRules applied = rules;
        if (!showViews()) {
            applied = applied.withoutEntryPart("views");
        }
        if (!showWorkPackages()) {
            applied = applied.withoutEntryPart("workpackages");
        }
        return applied;
    }

    static Set<Format> formats() {
        Set<Format> formats = EnumSet.noneOf(Format.class);
        for (Format format : Format.values()) {
            if (store().getBoolean(FORMAT + format.name().toLowerCase(Locale.ROOT))) {
                formats.add(format);
            }
        }
        return formats;
    }

    static void formats(Set<Format> formats) {
        for (Format format : Format.values()) {
            store().setValue(FORMAT + format.name().toLowerCase(Locale.ROOT), formats.contains(format));
        }
    }

    /** The address of Confluence, such as https://confluence.example.com; empty if not set up. */
    static String confluenceUrl() {
        return store().getString(CONFLUENCE_URL);
    }

    /** The user name for Confluence; empty: the password is a personal access token. */
    static String confluenceUser() {
        return store().getString(CONFLUENCE_USER);
    }

    static void confluence(String url, String user) {
        store().setValue(CONFLUENCE_URL, url.strip());
        store().setValue(CONFLUENCE_USER, user.strip());
    }

    /**
     * Confluence as set up in the preferences, with the password from the secure storage.
     *
     * @throws IllegalArgumentException if something is missing, saying what
     */
    static Confluence confluence() {
        if (confluenceUrl().isBlank()) {
            throw new IllegalArgumentException("Confluence is not set up yet: give its address, user name and password "
                    + "in Preferences > Documentation Export > Confluence.");
        }
        return new Confluence(confluenceUrl(), confluenceUser(), Secrets.confluencePassword());
    }

    /** Where in Confluence the last upload went, null for nowhere yet. */
    static ConfluenceTarget confluenceTarget() {
        String space = store().getString(CONFLUENCE_SPACE);
        if (space.isEmpty()) {
            return null;
        }
        String parent = store().getString(CONFLUENCE_PARENT);
        return new ConfluenceTarget(space, parent.isEmpty() ? null : parent, store().getString(CONFLUENCE_PATH));
    }

    static void confluenceTarget(ConfluenceTarget target) {
        store().setValue(CONFLUENCE_SPACE, target.spaceKey);
        store().setValue(CONFLUENCE_PARENT, target.pageId == null ? "" : target.pageId);
        store().setValue(CONFLUENCE_PATH, target.path);
    }

    /** The keys of the spaces opened last, the latest first. */
    static List<String> confluenceSpaces() {
        List<String> keys = new ArrayList<>();
        for (String key : store().getString(CONFLUENCE_SPACES).split(",")) {
            if (!key.isBlank()) {
                keys.add(key.strip());
            }
        }
        return keys;
    }

    static void confluenceSpaceUsed(String key) {
        List<String> keys = confluenceSpaces();
        keys.removeIf(k -> k.equalsIgnoreCase(key));
        keys.add(0, key);
        store().setValue(CONFLUENCE_SPACES, String.join(",", keys.subList(0, Math.min(keys.size(), RECENT_SPACES))));
    }
}
