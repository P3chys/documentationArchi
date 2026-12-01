package io.github.p3chys.documentationarchi.render;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * A page body as GitHub-flavoured Markdown, from the XHTML every output shares (see {@link Dialect}), so the Markdown
 * says what the other outputs say. What Markdown has no way to say is left out: colours, sizes and the clickable areas
 * of a view's picture; panels are quotes with their title in bold.
 */
final class Markdown {

    private static final Set<String> BLOCKS = Set.of("p", "div", "aside", "ul", "ol", "table", "pre", "hr", "h1", "h2",
            "h3", "h4", "h5", "h6", "blockquote");
    private static final Pattern SPACES = Pattern.compile("[ \\t\\r\\n]+");
    /** What would start a heading, a list, a quote, a rule or a fence at the start of a paragraph. */
    private static final Pattern BLOCK_START = Pattern.compile("^(#|[-+>](\\s|$)|-{3,}|~{3,})");
    private static final Pattern ENTITY = Pattern.compile("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[A-Za-z][A-Za-z0-9]{1,31});");
    /** The number of a numbered item at the start of a paragraph. */
    private static final Pattern NUMBER_START = Pattern.compile("^\\d+(?=[.)](\\s|$))");

    private Markdown() {
    }

    /** @param xhtml one or more blocks of XHTML, as {@link PageBody#render} gives them */
    static String of(String xhtml) {
        Element root;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setExpandEntityReferences(false);
            root = factory.newDocumentBuilder().parse(new InputSource(new StringReader("<root>" + xhtml + "</root>")))
                    .getDocumentElement();
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalStateException("A page is not well-formed XHTML: " + e.getMessage(), e);
        }
        return blocks(root).replaceAll("\n{3,}", "\n\n").strip() + "\n";
    }

    /** The children of an element as blocks, a blank line between each; loose text and inline elements make paragraphs. */
    private static String blocks(Node parent) {
        List<String> out = new ArrayList<>();
        StringBuilder inline = new StringBuilder();
        // a list right after one of its kind marks its items the other way, or Markdown would make the two one list
        String before = null;
        boolean other = false;
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element && BLOCKS.contains(name(n))) {
                int written = out.size();
                paragraph(inline, out);
                before = out.size() > written ? null : before;
                String name = name(n);
                boolean list = name.equals("ul") || name.equals("ol");
                other = list && name.equals(before) && !other;
                String block = list ? list((Element) n, name.equals("ol"), other) : block((Element) n);
                if (!block.isBlank()) {
                    out.add(block);
                    before = list ? name : null;
                }
            } else {
                inline.append(inline(n));
            }
        }
        paragraph(inline, out);
        return String.join("\n\n", out);
    }

    private static void paragraph(StringBuilder inline, List<String> out) {
        String text = inline.toString().strip();
        inline.setLength(0);
        if (!text.isEmpty()) {
            out.add(lead(text));
        }
    }

    /** A paragraph that would start a heading, a list or a quote, escaped so that it stays a paragraph. */
    private static String lead(String text) {
        Matcher number = NUMBER_START.matcher(text);
        if (number.find()) { // a digit can't be escaped, "\1." would show its backslash: the . or ) after it can
            return number.group() + "\\" + text.substring(number.end());
        }
        return BLOCK_START.matcher(text).find() ? "\\" + text : text;
    }

    private static String block(Element e) {
        String name = name(e);
        switch (name) {
            case "h1":
            case "h2":
            case "h3":
            case "h4":
            case "h5":
            case "h6": {
                // the parser unescaped the id; a model's ids can hold anything, so it is escaped again
                String anchor = e.getAttribute("id").isEmpty() ? "" : "<a id=\"" + Xml.escape(e.getAttribute("id")) + "\"></a>\n";
                return anchor + "#".repeat(name.charAt(1) - '0') + " " + inlines(e).strip();
            }
            case "p":
                return e.getAttribute("class").contains("panel-title") ? strong(inlines(e).strip()) : lead(inlines(e).strip());
            case "div":
            case "aside":
            case "blockquote": {
                String c = e.getAttribute("class");
                String body = blocks(e);
                return c.contains("panel") || c.contains("note-box") || !name.equals("div") ? quote(body) : body;
            }
            case "ul":
            case "ol":
                return list(e, name.equals("ol"), false);
            case "table":
                return table(e);
            case "pre":
                return fence(e.getTextContent(), e.getAttribute("class").contains("sql") ? "sql" : "");
            case "hr":
                return "---";
            default:
                return blocks(e);
        }
    }

    private static String quote(String body) {
        return body.isBlank() ? "" : "> " + body.replace("\n", "\n> ").replace("\n> \n", "\n>\n");
    }

    /** @param other marked with {@code )} or {@code *} instead of {@code .} or {@code -} */
    private static String list(Element list, boolean ordered, boolean other) {
        List<String> items = new ArrayList<>();
        int number = list.getAttribute("start").matches("\\d{1,9}") ? Integer.parseInt(list.getAttribute("start")) : 1;
        for (Node n = list.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element) || !name(n).equals("li")) {
                continue;
            }
            String marker = ordered ? number++ + (other ? ") " : ". ") : other ? "* " : "- ";
            String indent = " ".repeat(marker.length());
            String body = blocks(n);
            items.add(marker + body.replace("\n", "\n" + indent).replaceAll("\n +\n", "\n\n"));
        }
        return String.join("\n", items);
    }

    /** A GFM table: its first row is the header; what a cell holds in lines is one line with line breaks. */
    private static String table(Element table) {
        List<List<String>> rows = new ArrayList<>();
        rows(table, rows);
        if (rows.isEmpty()) {
            return "";
        }
        int columns = rows.stream().mapToInt(List::size).max().orElse(0);
        StringBuilder s = new StringBuilder();
        for (int r = 0; r < rows.size(); r++) {
            List<String> row = rows.get(r);
            s.append('|');
            for (int c = 0; c < columns; c++) {
                s.append(' ').append(c < row.size() ? row.get(c) : "").append(" |");
            }
            s.append('\n');
            if (r == 0) {
                s.append("|").append(" --- |".repeat(columns)).append('\n');
            }
        }
        return s.toString().strip();
    }

    private static void rows(Node parent, List<List<String>> rows) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) {
                continue;
            }
            if (name(n).equals("tr")) {
                List<String> cells = new ArrayList<>();
                for (Node c = n.getFirstChild(); c != null; c = c.getNextSibling()) {
                    if (c instanceof Element && (name(c).equals("td") || name(c).equals("th"))) {
                        cells.add(blocks(c).replace("|", "\\|").replaceAll("\\s*\n+\\s*", "<br>"));
                    }
                }
                rows.add(cells);
            } else if (!name(n).equals("table")) { // thead, tbody; a table in a table stays its own
                rows(n, rows);
            }
        }
    }

    private static String fence(String code, String language) {
        String fence = "```";
        while (code.contains(fence)) {
            fence += "`";
        }
        return fence + language + "\n" + code.replaceAll("\\s+$", "") + "\n" + fence;
    }

    private static String inlines(Node parent) {
        StringBuilder s = new StringBuilder();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            s.append(inline(n));
        }
        return s.toString();
    }

    private static String inline(Node n) {
        if (n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE) {
            return escape(SPACES.matcher(n.getNodeValue()).replaceAll(" "));
        }
        if (!(n instanceof Element)) {
            return "";
        }
        Element e = (Element) n;
        switch (name(e)) {
            case "strong":
            case "b":
                return around(inlines(e), "**");
            case "em":
            case "i":
                return around(inlines(e), "*");
            case "s":
            case "del":
            case "strike":
                return around(inlines(e), "~~");
            case "code":
                return code(e.getTextContent());
            case "br":
                return "<br>";
            case "img":
                return "![" + escape(e.getAttribute("alt")) + "](" + url(e.getAttribute("src")) + ")";
            case "map":
            case "area":
                return "";
            case "a": {
                String href = e.getAttribute("href");
                String label = inlines(e).strip();
                return href.isEmpty() || href.equals("#") || label.isEmpty() ? label : "[" + label + "](" + url(href) + ")";
            }
            case "span": {
                String c = e.getAttribute("class");
                if (c.startsWith("tag")) {
                    return code(e.getTextContent());
                }
                String text = inlines(e);
                return e.getAttribute("style").contains("line-through") ? around(text, "~~") : text;
            }
            default:
                return BLOCKS.contains(name(e)) ? " " + blocks(e).replace("\n", " ") + " " : inlines(e);
        }
    }

    /** Emphasis around the text, outside the spaces at its ends: Markdown ignores "** bold **". */
    private static String around(String text, String marker) {
        String inner = text.strip();
        if (inner.isEmpty()) {
            return text;
        }
        int start = text.indexOf(inner);
        return text.substring(0, start) + marker + inner + marker + text.substring(start + inner.length());
    }

    private static String strong(String text) {
        return text.isEmpty() ? "" : "**" + text + "**";
    }

    private static String code(String text) {
        String fence = "`";
        while (text.contains(fence)) {
            fence += "`";
        }
        String pad = text.startsWith("`") || text.endsWith("`") ? " " : "";
        return fence + pad + text + pad + fence;
    }

    /** A link target; one with spaces or brackets in angle brackets, as CommonMark allows. */
    private static String url(String href) {
        return href.matches(".*[\\s()<>].*") ? "<" + href.replace("<", "%3C").replace(">", "%3E") + ">" : href;
    }

    /**
     * Text with what Markdown would read as markup escaped; a "<" only where it could start an HTML tag, a "&" only
     * where it starts an entity such as &amp;nbsp; written in the text.
     */
    private static String escape(String text) {
        StringBuilder s = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : ' ';
            if ("\\`*_[]".indexOf(c) >= 0 || c == '<' && (Character.isLetter(next) || "/!?".indexOf(next) >= 0)
                    || c == '&' && ENTITY.matcher(text).region(i, text.length()).lookingAt()) {
                s.append('\\');
            }
            s.append(c);
        }
        return s.toString();
    }

    private static String name(Node n) {
        return n.getNodeName().toLowerCase(Locale.ROOT);
    }
}
