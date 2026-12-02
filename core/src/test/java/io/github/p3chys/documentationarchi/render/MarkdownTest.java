package io.github.p3chys.documentationarchi.render;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MarkdownTest {

    @Test
    void tableWithHeaderRowAndCellsOnOneLine() {
        String md = Markdown.of("<table><thead><tr><th>Column</th><th>Meaning</th></tr></thead><tbody>"
                + "<tr><td>id</td><td><p>Key | unique</p><p>Never <strong>null</strong></p></td></tr>"
                + "<tr><td>name</td></tr></tbody></table>");

        assertThat(md).isEqualTo("| Column | Meaning |\n| --- | --- |\n| id | Key \\| unique<br>Never **null** |\n"
                + "| name |  |\n");
    }

    @Test
    void sqlAndCodeKeepTheirText() {
        String md = Markdown.of("<pre class=\"sql\"><strong>SELECT</strong> *\n<strong>FROM</strong> [orders]</pre>"
                + "<p>Call <code>a`b</code> first.</p>");

        assertThat(md).isEqualTo("```sql\nSELECT *\nFROM [orders]\n```\n\nCall ``a`b`` first.\n");
    }

    @Test
    void nestedListsIndentUnderTheirItem() {
        String md = Markdown.of("<ul><li>One<ul><li>One a</li></ul></li><li><p>Two</p><p>more</p></li></ul>"
                + "<ol><li>First</li><li>Second</li></ol>");

        assertThat(md).isEqualTo("- One\n\n  - One a\n- Two\n\n  more\n\n1. First\n2. Second\n");
    }

    @Test
    void textThatLooksLikeMarkupStaysText() {
        String md = Markdown.of("<p># not a heading, 2*3 and a_b, &lt;b&gt;bold&lt;/b&gt; and x &lt; y</p>"
                + "<p>- not a list</p>");

        assertThat(md).isEqualTo("\\# not a heading, 2\\*3 and a\\_b, \\<b>bold\\</b> and x < y\n\n\\- not a list\n");
    }

    @Test
    void emphasisAroundTheWordsNotTheSpaces() {
        assertThat(Markdown.of("<p>a<strong> bold </strong>b <em>it</em> <span style=\"text-decoration: line-through;\">"
                + "gone</span></p>")).isEqualTo("a **bold** b *it* ~~gone~~\n");
    }

    @Test
    void panelsAreQuotesAndLinksKeepTheirTarget() {
        String md = Markdown.of("<div class=\"panel info\"><p class=\"panel-title\">Info</p><p>Read "
                + "<a href=\"other page.md#e-1\">this</a> and <a href=\"#\">nothing</a>.</p></div>");

        assertThat(md).isEqualTo("> **Info**\n>\n> Read [this](<other page.md#e-1>) and nothing.\n");
    }

    @Test
    void anchorIdsStayInTheirAttribute() {
        assertThat(Markdown.of("<h3 id=\"e-x&quot;&gt;&lt;script&gt;\">Name</h3>"))
                .isEqualTo("<a id=\"e-x&quot;&gt;&lt;script&gt;\"></a>\n### Name\n");
    }

    @Test
    void numberedListStartsAtItsFirstNumber() {
        assertThat(Markdown.of("<ol start=\"3\"><li>three</li><li>four</li></ol>")).isEqualTo("3. three\n4. four\n");
    }

    @Test
    void listsOneAfterAnotherStayApart() {
        // Markdown joins lists of the same kind with only a blank line between them into one
        assertThat(Markdown.of("<ol><li>a</li></ol><ol><li>b</li></ol><ul><li>c</li></ul><ul><li>d</li></ul>"
                + "<p>x</p><ul><li>e</li></ul>"))
                .isEqualTo("1. a\n\n1) b\n\n- c\n\n* d\n\nx\n\n- e\n");
    }

    @Test
    void paragraphThatIsOnlyAListMarkOrARuleStaysAParagraph() {
        assertThat(Markdown.of("<p>-</p><p>1.</p><p>+</p><p>---</p><p>~~~</p>"))
                .isEqualTo("\\-\n\n1\\.\n\n\\+\n\n\\---\n\n\\~~~\n");
    }

    @Test
    void numberAtTheStartOfAParagraphIsEscapedWhereMarkdownReadsTheEscape() {
        // a backslash before a digit is no escape: it would show
        assertThat(Markdown.of("<p>1. one</p><p>12) twelve</p>")).isEqualTo("1\\. one\n\n12\\) twelve\n");
    }

    @Test
    void entityWrittenInTheTextStaysText() {
        assertThat(Markdown.of("<p>a&amp;nbsp;b &amp;#60; AT&amp;T &amp; co</p>")).isEqualTo("a\\&nbsp;b \\&#60; AT&T & co\n");
    }

    @Test
    void notWellFormedSaysSo() {
        assertThatThrownBy(() -> Markdown.of("<p>open")).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not well-formed");
    }
}
