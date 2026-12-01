# documentationArchi

An [Archi](https://www.archimatetool.com) plugin that turns an ArchiMate model into readable documentation: **HTML
pages**, a **PDF document**, **Confluence pages** and, when you ask, **Markdown pages**. You get one page per view, with its picture and a description of
every element on it, formatted from the descriptions you already write in Archi.

Requires Archi 4.9 or later. One plugin file works with every Archi version, on Windows and macOS.

**New here? Read the [User Guide](docs/user-guide.md)** ([PDF](docs/user-guide.pdf)) – installation and every
function, with screenshots.

- [Install](#install)
- [Export documentation](#export-documentation)
- [What a page contains](#what-a-page-contains)
- [Structure by microservice](#structure-by-microservice)
- [Documentation Preview](#documentation-preview)
- [Print order](#print-order)
- [Check Documentation](#check-documentation)
- [Model conventions (HaF)](#model-conventions-haf)
- [Work packages (Jira tickets)](#work-packages-jira-tickets)
- [What changed since the last export](#what-changed-since-the-last-export)
- [Formatting descriptions](#formatting-descriptions)
- [Changing how things look](#changing-how-things-look)
- [Assets: pictures and files](#assets-pictures-and-files)
- [Confluence](#confluence)
- [Command line](#command-line)
- [For developers](#for-developers)

---

## Install

1. Download `documentationArchi-<version>.archiplugin` from the
   [releases page](https://github.com/P3chys/documentationArchi/releases).
2. In Archi: **Help > Manage Plug-ins... > Install New...**, choose the file, restart Archi. To upgrade, remove the old
   version in the same dialog first.

| Archi       | Tested in    |
|-------------|--------------|
| 4.9.x       | 4.9.3        |
| 5.0 – 5.3   | 5.1.0, 5.3.0 |
| 5.4 – 5.9   | 5.4.3, 5.9.0 |
| 5.10 and up | 5.10.0       |

## Export documentation

Right-click in the **Models** tree, or in a view (ArchiMate, sketch or canvas), and choose **Documentation > Export...**.
What you right-clicked decides what is exported:

| Selected | Exported |
|----------|----------|
| the model | every view, plus an overview page, a page for elements that are in no view, one for the work packages and one for the labels |
| work packages | only the elements they change, see [Work packages](#work-packages-jira-tickets) |
| a folder | everything in it |
| views | those views |
| elements | their own page ("Selected elements") |
| a relationship | the elements at both ends |
| objects in a view | their elements; a note or group means its view |

The dialog asks for a folder and the formats (HTML, PDF, Confluence, Markdown). The export goes into a subfolder named after
what is exported: the model, the work package, the view, the element or the folder (several: the first three names
and "and 2 more"), so exporting one view does not replace the export of another, and you're asked before files in it are replaced. When it finishes, **Open Folder** shows the result:

```
<name>/
  html/index.html, html/<view>.html, html/elements_a-z.html, html/elements_by-type.html, html/search.js,
  html/images/, html/assets/, html/style.css
  <name>.pdf, assets/                  (assets/ holds the files the PDF links to)
  confluence/pages/, confluence/attachments/, confluence/manifest.json, confluence/upload_to_confluence.py
  markdown/index.md, markdown/<view>.md, markdown/images/, markdown/assets/
```

**Markdown pages** are for a Git repository, a GitHub or GitLab wiki, or reading as text: one `.md` file per page
(GitHub-flavoured Markdown), with the view's picture, the descriptions, tables, SQL blocks and links between the pages
and to each element's description. Markdown has no colours or text sizes, so the formatting keeps bold, italic,
strikethrough and code; panels become quotes with their title in bold, tags become `CODE` labels, and a view's picture
is not clickable. Markdown is not ticked until you tick it once; the dialog remembers your choice.

The export runs in the background, so you can keep working; the Progress view shows the view being drawn and the
format being written, and **Cancel** there stops it. A re-export replaces the folders it owns (`html/`, `assets/`,
`confluence/` and the PDF, each only if that format is exported now), so files of renamed or deleted views do not
stay behind. The new files are written next to the old ones and swapped in at the end: a cancelled or failed export
leaves the previous one as it was, and the model tree marks do not change. Nothing else in the folder is touched.
While it runs, the pictures of the views wait in temporary files instead of memory; they are deleted when the export
ends, however it ends.

## What a page contains

The overview page ends with one line, and the first page of the PDF as well: "Generated 2026-11-10 14:03 from
&lt;model&gt;". When the model sits in a cooperativeArchi workspace (a `.coarchi` folder next to the model file) it
continues with " – &lt;branch&gt; ＠ &lt;short commit&gt;", read from that repository's files; the Confluence pages
don't have the line.

Each view gets a page with, in this order: the view's description, the list of its elements (with their types), its
picture, its properties, the text of its notes, the views it refers to, and then each element described in full.
That means its description, its properties (a short list, *Owner: Team C*), its relationships to other elements of
the view (a compact list, one line each: *→ triggers «Process» Pay*, the relationship's type and name small and grey,
its description after a dash; a description with SQL, a table or a list goes under the line), the views it appears
on, and its relationships to elements outside the view, grouped by type.

- An element is described once, on the first page that shows it. Later pages link to that description, and links
  work in all three formats.
- To choose the page yourself, select the elements in a view, right-click and choose **Documentation > Describe Here**: the export
  then describes them on that view's page whenever the view is part of the export (otherwise on the first page, as
  usual). On elements already described there it reads **Stop Describing Here** and takes it back; **Undo** does too. It is kept in
  the model as a `doc:home` property of the element (the view's id), which the export never shows.
- With more than one page there is an overview page listing all of them. The model's purpose and properties go there.
  An export of the whole model or of a folder lists the views under their folders (below *Views*) as headings, with
  each folder's description, sorted by name as the Models tree shows them; the PDF bookmarks nest the same way, and
  in Confluence each folder becomes a page that holds its views. A model without such folders is listed as before.
- The pictures are drawn at twice the size, so they stay sharp in the PDF and when zooming in.
- Click an element in a view's picture to go to its description, on the same page or the one that describes it, in
  the HTML pages and the PDF (not in Confluence). Elements that the export describes nowhere aren't clickable. On a
  web page such a picture is shown at its own width, and a wide one scrolls sideways instead of shrinking.
- The PDF has bookmarks for every page. With more than one page it starts with a cover (the model's name, the
  "Generated" line and the start of its purpose) and a table of contents with page numbers, nested as the folders.
  Each page has its title at the top and the model's name and "Page n of m" at the bottom, and a view with a picture
  clearly wider than tall gets landscape pages. The rule lines `pdf cover off`, `pdf contents off` and
  `pdf landscape off` switch these off.
- Every HTML page has a sidebar with the pages under their folders (the current one highlighted, folders fold), an
  **Elements A–Z** page and an **Elements by type** page listing every described element, and a search box that
  finds views and elements by name, type and description as you type. It works from the disk, without a server; with
  JavaScript off the sidebar is a plain list. The sidebar is never printed and moves above the page on narrow
  screens.
- Elements that sit in a group of the view (Archi's visual *Group*) come under the group's name, in the list of
  elements and among the descriptions, group after group as they are on the view; the print order applies inside
  each group. Elements in no group come first.
- An element drawn inside another one, with no relationship between the two, says so in its description:
  *Part of: Core System*, and the other one *Contains: Billing Module*.
- An element or relationship with a specialization (Archi's **Specializations Manager**) shows it with its type:
  *<<Business Actor: Broker>>*.
- A sketch or canvas view has its picture and, under *Notes*, the texts of its objects: each sticky, actor, block
  and group with its name in bold and its text (a canvas sticky's notes too), formatted like any description.
- Junctions are never described or listed. A relationship to a junction is followed through it (and through
  junctions after it) to the elements on the other side, and shown as one relationship to all of them: *→ Triggering:
  Check claim or Reject claim* for an Or junction, *and* for an And junction.

## Structure by microservice

By default an element is described once, on the first view that shows it. A model that is organised by microservice
can instead be documented by microservice: put `structure microservices` in the rules (or choose **Structure: By
microservices** in the preferences). It applies to exports of the whole model and of folders.

A folder directly below **Views** is a microservice, and so is a folder of the same name (case and spaces around it
don't matter) directly below **Application**, **Business** or another folder of elements:

```
Application/Orders/Order Service, API orders/getOrder, ...      the microservice's elements
Views/Orders/BE/Orders API, Create order process                its views
Views/Orders/FE/...
Views/Application Landscape                                     a view of no microservice
Views/Landscape/Booking end to end                              also: no folder of elements is called Landscape
```

- **Each microservice gets a page** named after it, with the description of its folder (the one below Views, else the
  one below Application) and **all its elements described in full**, by layer and under their type (*Application
  Interface*, *Application Process*...). Links to an element from anywhere lead there; so do the Elements A–Z and
  by type pages, and the search. In Confluence this page is the microservice's folder page, with its views below.
- **Its views describe its elements again**, in full, with a line *Defined in: Orders* to the microservice's page,
  so each view's page reads on its own.
- **Views of another microservice show the element in brief**: the first sentence of its description, its
  relationships on that view (*→ is used by Web Shop – checkout*) and *Defined in: Orders*. A view directly in
  Views (a landscape) shows all its elements so, and so does a view in a folder of views that no folder of elements
  matches, such as *Views/Landscape*: a plain folder, which keeps such views together in Confluence.
- **Elements of no microservice** (directly in Application or another folder of elements) are described on a page
  **Shared**; work packages keep their own page in an export of the whole model. A folder of elements without views
  (*Technology/Platform*) still gets a page of its own.
- **Confluence titles of the folders in a microservice** start with its name, *Orders – BE*, *Web Shop – FE*: titles
  are unique in a Confluence space, and each microservice has its BE and FE.
- **Check Documentation** lists the elements on a microservice's views that are in no microservice's folder (views
  in a plain folder such as *Landscape* aren't a microservice's).
- **Describe Here** does not apply: the folder decides.

## Documentation Preview

See how a description comes out without exporting: **Window > Documentation Preview** opens a view that shows the
selected element, relationship or view as the HTML export shows it, using the same formatting rules (including the
model's `documentation.rules`) and the same pictures and assets. Right-click anything in the **Models** tree or in a
view and choose **Documentation > Show in Preview** to open it on that object.

- A view shows its whole page, with its picture; an element its description, saying which page it is on; a
  relationship the descriptions of the elements at both ends; the model its overview page.
- It follows the selection in the Models tree and in the views, and shows a change (a description typed in the
  Properties view, a property, a rename) half a second after you stop typing. The picture of a view is only drawn
  again when that view changes.
- A link to another element or view shows that one in the preview. Web links open in your browser, assets with
  their program if they are documents or pictures (never a program, script or macro file). Scripts never run.
- Missing assets show in red, as in the export. Previewing never changes the model and never counts as an export
  for the marks in the Models tree.

## Print order

Elements are described in alphabetical order unless you set an order. Right-click a view (in the Models tree or in
the view) and choose **Documentation > Print Order...**. Move elements with the buttons, **Alt+Up / Alt+Down** or by dragging, then
**OK**. **Remove Order** goes back to alphabetical.

The order is kept in the model, the way modellers often do it by hand: a Grouping called `PrintOrder` on the view,
with associations named `001`, `002`, `003`... from each element to it. You can also draw these yourself, and any
element with the specialization `PrintOrder` (of any type and name) is such a marker too. Elements linked to the
view's PrintOrder come first, by the first number in the relationship's name (`pos 20` is 20; of several, the
smallest), and the others follow alphabetically. A PrintOrder that is not on the view (one of another view) does not change its order.
The PrintOrder element and its links never appear in the export or its pictures. **Undo** takes a change back.

## Model conventions (HaF)

Models written for HaF, the earlier documentation scripts, use these conventions; the export reads them the same way.

- **Tokens:** `˝˝NAME˝˝` or `˝NAME˝` (U+02DD, as HaF writes them; also `` `NAME` ``) in an element's description names
  one of its relationships, of any type and either way round: the relationship named exactly so, delimiters included
  (`˝˝0035˝˝`), else by the name inside. Where the token stands, the export writes what HaF writes:
  - a **sentence** for most relationships, on the token's own line: *triggers «Process»Pay*, followed by the
    relationship's description in grey and, for serving (and triggering without a description), the other element's
    business description in grey italics, in parentheses; a description holding a `<tbl>` or SQL makes the sentence a
    block of its own, the table under it. An access names its object without the type (*read from [table ORDERS]*);
  - for a **composition** to a part of the element's own type, the part described in full, indented: its heading
    `«Type»Name`, its description with its own tokens, its roles and the accesses its text leaves out; a part already
    being described says *[recursive reference: Name]*; each level has its own coloured bar. A composition to another
    type is just the linked name;
  - for an **access**, its SQL or parameters (below); for an `[auth]` role, the role line.

  Relationships going out that a token wrote in are not listed again; incoming ones stay. A token no relationship has
  stays as written. Check Documentation reports both kinds of broken tokens.
- **How relationships read:** each relationship line says what it does, with the type (and specialization) under
  it: *triggers* / *is triggered by*, *is used by* / *use* (serving), *composed of* / *is a part of*, *associated
  with*, *realizes*, *influences*, *flows to* / *flows from*, and for an assignment from a component *provides* (a
  service), *publishes* (an interface), *generates* (an event), *implements* (a process or function), from an
  interface to a service *publishes*, read backwards *is provided by*, *is published on* and so on. A relationship
  name that is only a token (`˝˝0035˝˝`) is not printed.
- **Business description:** the text between a leading `Description:` and `Technically:`. A description not written
  that way has none.
- **Access:** what it does is the name of its specialization (`select`, `update`, `insert`...), else Archi's access
  type: *read*, *write*, *read/write*, and a plain *access* counts as *write* as in HaF. It reads *select from*,
  *insert into* (backwards *is read by* / *is written by*).
  - `select` with `<sellist>...</sellist>`: one SQL block `select`, the list's lines as written, `from <target>`, then
    the other lines of the description (the WHERE part);
  - `update` with `<updList>...</updList>`: `update <target>`, the list's lines as written (write the `set`
    yourself), the other lines. A second opening tag closes a list too;
  - `select` of an element named `[select] ...`: that element's description as the query, then the access's
    description;
  - to an element named `[parameters] ...`: a section *Input parameters* (read, input) or *Output* (write, output),
    *Request* / *Response* for an element named `[api] ...`, else titled with the parameters' name, holding their
    description. Where no token puts it, it follows the description. `[parameters]` elements are never listed among
    the related elements.
- **Roles:** each association to a Business Role named `[auth] DEV` (any case) prints a line *Available only for role
  DEV and higher.*, in the order VIEW, DEV, OPE, ADMIN (ADMIN and other roles without "and higher"); it is not listed
  as an association.
- **Confluence pages:** an element with a property `confluenceUrl` is documented there: every link to it goes to
  `<url>#id-<PageTitle>-<«Type»Name>`, Confluence's anchor of its heading (spaces and `-` left out, `+` and `%20` out
  of the title, other than ASCII percent-encoded, the type without Business/Application/Technology). An address with
  a `#` is used as it is; one that names the page only by its id (`.../pages/12345`) links to the page, and the export
  says so once. Only `http(s)` addresses are used. The element's own heading links there too, and the property itself
  is never printed.
- **Jira:** with the rule line `jira https://jira.example.com/browse/`, a work package named exactly like a ticket
  (`RBWDP-20025`, not `RBWDP-20025 portal`) has its heading and every link to it go to the ticket.
- **Looks:** the rule line `type style haf` shows types as HaF does, `«Process»Pay` instead of
  `<<Business Process>> Pay`; `workpackage one-page` exports a work package as one page, its description and then
  each element it changes described in full, in the order of the numbers on its links (see *Order* under Work
  packages), under the title linked to the ticket.

Elements with neither a Confluence page nor a ticket link to their description in the export. A work package export
links to its own descriptions first, see [Work packages](#work-packages-jira-tickets).

## Work packages (Jira tickets)

A work package is an ArchiMate **Work Package** element named after its Jira ticket, such as `RBWDP-20025`. Linking
an element to it says that the element changes within that ticket, and exporting the work package gives the
developers a specification of just those elements.

**Everything in one window:** right-click anything in a model and choose **Documentation > Work Packages...**. It
lists every work package with the number of elements it changes and how many of them no export shows as they are
now (see below). Select one or more to see their elements, then **Export...** them or **Show in Model Tree**. Every
change in the window is made at once and **Undo** takes it back, so there is only **Close**.

**Link elements:** select one or more elements (in the Models tree or in a view) first, then open the same window
from their menu. Tick the work packages that change them, untick to take them off, or type a new ticket key under
**New work package** and press **Add and Link** (it is created in *Implementation & Migration*). A grey tick means
only some of the selected elements are linked; it stays as it is unless you click it. Set the **Jira address** in
**Preferences > Documentation Export > General** and every ticket links to Jira.

The links are plain associations between the element and the work package, either way round, so you can also draw
them yourself. An element can be in several work packages, and the model can have as many as you need.

**Order:** start the name of an element's link with a number, `001`, `002`, `003`..., and the work package's export
lists and describes its elements in that order, whatever views they are on (the views' own pages keep their print
order). With a kind of change, write it after the number: `002 change`. Elements whose link has no number come
after, by name. When two elements have the same number, the export asks whether to list those by name or to cancel
so you can number them again; the command line lists them by name and says so.

**Export a work package:** right-click it and choose **Documentation > Export...** (several selected work packages go
into one export). The export holds:
- a first page named after the ticket, with the work package's description and properties (the specification) and
  the list of the elements it changes,
- the views that show any of these elements, each with its full picture but describing only those elements,
- the elements that are on no view.

A work package export links within itself: a link to an element it describes jumps to that description even when the
element has a Confluence page or ticket, and only elements it leaves out link to Confluence or Jira. That holds for
references and relationships, and for Confluence or Jira addresses pasted into descriptions: one that is exactly an
exported element's address (with its heading's anchor; `http`/`https`, capitals, encoding, `+` or spaces aside) links
to its description. A page without an anchor, by id or as a short link stays on Confluence. Other exports link to the
Confluence page or ticket wherever there is one.

In every export, an element's description ends with the work packages that change it (*Work packages: RBWDP-20025*)
instead of listing the links among its relationships. A whole-model export has a *Work packages* page describing each
ticket with the elements it changes.

**Kind of change:** with elements selected, choose the **Kind of change** (*new*, *change*, *remove*) before ticking.
It becomes the name of the link, so you can also write it on a link you draw yourself, and the documentation shows it
next to the ticket and the element: *Work packages: RBWDP-20025 (new)*. *(not said)* leaves the links as they are.

**Marking a ticket done:** when a ticket is done, select it and press **Mark Done**. The work package stays in the
model with its links, but the window, the *Work packages* page and the elements' descriptions no longer list it;
exporting it directly still gives its specification. Tick **Show work packages marked done** to see them and
**Reopen** one. It sets the property `doc:closed` on the work package, and **Undo** takes it back.

**What changed without a ticket:** **Changed Since Publish...** finds the elements that the documentation shows
differently from what was published (see *Publishing*) and that no open work package changes yet, and lists them in
the same window, ready to tick, with the kind of change it found: *new* for an element added since, *change* for one
that says something else.

## Check Documentation

Right-click anything in a model and choose **Documentation > Check...** to list problems without exporting:

- elements and views without a description,
- elements that are on no view (work packages are not expected on one),
- views (ArchiMate) without elements,
- `[[asset:...]]` references whose file is missing or ambiguous (several files have that name),
- `[[ref:...]]` references to objects that no longer exist,
- `#words` that look like a label but are not a configured one: they differ from one by one or two characters
  (`#rsik` for `#risk`),
- `˝˝NAME˝˝` and `˝NAME˝` tokens in an element's description that match no relationship of the element (a relationship
  named exactly like the token),
- malformed tokens: an odd number of `˝`, or a `¨` typed for one,
- work packages that change no element,
- with `structure microservices`: elements on a microservice's views that are in no microservice's folder.

Objects the rules leave out of the export are not checked.

The dialog groups the findings by kind with counts, and **Show in Model Tree** selects the objects of the chosen ones.

## What changed since the last export

The Models tree shows what no documentation export reflects yet, with a small mark after the name:

| Mark | Means |
|------|-------|
| orange dot | the element, relationship or view changed since the last export that showed it |
| blue dot | no export showed it yet (a new element, or one never exported) |
| orange / blue ring | a folder (or the model) holding such objects, so you find them with the tree collapsed |
| light orange dot / ring | only the layout of a view changed since (a box moved or resized, bend points, fonts, colours); what it says is as exported |

Tick **Ignore layout-only changes** in the preferences (default off) to hide the light orange marks.

Hover over a mark to see what it means and when the object was last exported. Any export counts: export a work
package and its elements are up to date again. A view counts as changed when anything on it moves or changes, or an
element on it is renamed, since its picture changes. PrintOrder and its links never get a mark.

The plugin remembers what each export showed in Archi's own settings folder (per model, per computer), not in the
model, so exporting doesn't change the model. To hide the marks, untick **Mark what no export shows yet** (group *Models tree*)
in **Preferences > Documentation Export > General**.

### Publishing: what the readers have

Tick **Publish** in the export dialog when an export is the documentation your readers get. The plugin then notes
what that export shows in a file `documentation.published` next to the model file, and two things follow:

- **Marks for the whole team.** An object counts as exported if your own exports show it as it is, or the published
  documentation does. Share the file with the model (cooperativeArchi 1.6.1 and later does it for you; otherwise copy
  it) and a colleague who never exported anything sees the same marks as you: only what the readers don't have yet.
- **A page "Changes since ...".** Every later export of the whole model starts with a page listing the views and
  elements added, changed and removed since the documentation was published, with each changed name, description,
  property and relationship before and after, and links to where they are described now.

Publishing a part (a work package, some views) keeps what was published of the rest. An export without **Publish**
is a preview: it changes nothing in that file. The model must have been saved, so the plugin knows where the file
goes. The file is text and is written in the same order each time; it is not meant to be edited.

## Formatting descriptions

Write these in any description (of the model, a view, an element or a relationship), in notes and in property
values. They look the same in HTML, the PDF and Confluence (as Confluence's own panels, labels and code blocks).

| Write | Result |
|-------|--------|
| `INFO: text`, `NOTE: text`, `TIP: text`, `WARNING: text` at the start of a line | a coloured panel with that title, up to the next blank line |
| `<#>a remark</#>` (or up to the next blank line) | a note panel without a title |
| `<#>` and `</#>` on lines of their own | a note panel up to `</#>`, across blank lines; it may hold SQL, tables, lists |
| `#risk` or `[[risk]]` | a label; built in: `risk` (red), `deprecated` (grey), `todo` and `draft` (yellow), `new` (green) |
| `Description:`, `Technically:` anywhere | bold |
| `[ORDERS]` | a table name, coloured |
| `'ACTIVE'` | a constant, coloured: capitals, digits, `_ ( ) :` in single quotes, with a capital (`'TYPE_1'`, `'NVL(X)'`; not `'hello'`, `'2024'`) |
| `{client_id}` | a variable, coloured |
| `<sql>select ...</sql>` | an SQL code block; in HTML and PDF keywords at the start of a line (`SELECT`, `FROM`, `WHERE`, `LEFT JOIN`...) are bold and `'CONSTANT'`, `{variable}`, `[object]` coloured (in Confluence: the code macro with SQL highlighting) |
| `https://...` | a link |
| `[[asset:file.png]]`, `<ass>file.png</ass>` | a picture or file from the Assets folder, see [Assets](#assets-pictures-and-files) |
| `<tbl>` ... `</tbl>` | a table of the lines starting with `\|`, the first its header; no line of dashes needed; a line without `\|` goes on in the last cell. HaF form: rows `a \| b \|` with no leading `\|`; a line not ending in `\|` goes on in the last cell on the next line |
| a line of only `<name>` ... `</name>` | indents the lines in between by 20px per level; the tag lines are printed; `<section end>` ends all levels |
| `- item`, `* item`, `1. item` at the start of a line | a bullet or numbered list; an indented line goes on with the item; numbered items with blank lines between them stay one list while the numbers go on, and a list starts at the number written |
| `**bold**`, `*italic*` | bold, italic (a `*` with a space or a digit beside it, as in `select *` or `2*3`, stays a `*`) |
| `[the spec](https://...)` | a link with that text (`[ORDERS]` alone stays a table name) |
| a `\| A \| B \|` line, then `\|---\|---\|`, then rows | a table with a header row; without the line of dashes the `\|` stays text |
| ```` ```java ```` ... ```` ``` ```` or `<code lang="java">...</code>` | a code block, the language optional (in Confluence: the code macro) |
| `[[ref:<id>]]`, `[[ref:<id>\|label]]` | a link to that element or view showing its current name, or the label; its plain name when the export leaves it out |
| blank line | a new paragraph; single line breaks stay |

Keywords ignore case. Labels and panels only work for configured keywords (see below), so other `#words` stay as
they are.

**Insert Reference...** (right-click one element, relationship, view, note or the model, in the Models tree or in a
view) picks an element or view and adds its `[[ref:...]]` at the end of the description; **Undo** takes it back.
Renaming the target later never leaves an old name in the export.

A whole-model export has a **Labels** page: for each configured label in use (`#risk`, `#todo`...), the views,
elements and relationships whose description, notes or property values carry it, each linking to where it is
described (a relationship, to the element it is described with).

## Changing how things look

**Views and work packages:** untick **Show the views an element appears on** or **Show the work packages that change an element** in **Preferences > Documentation Export** to leave the *Views: ...* or *Work packages: ...* line out of every element's description. The ticks belong to your computer and apply to every export from it, whichever rules file the model has; to leave them out for everyone, put an `entry` line without `views` or `workpackages` in `documentation.rules`.

**Tools > Documentation > Settings...** (the same page as **Preferences > Documentation Export**) has three tabs. **Confluence** holds where Confluence is
and who signs in, see [Confluence](#confluence). **General**
holds the **Jira address**, the language, the element type style, the work package export, the assets folder, the PDF
and HTML layout, the properties and labels to leave out, and the change marks. **Formatting** lists everything whose
look you can change:

- **Page parts:** the colour, size and effects of headings (levels 1–4), of the `[table]`, `'constant'` and `{variable}`
  tokens, and of SQL blocks, including Confluence's code theme and line numbers. **Reset** restores the default.
- **Keywords:** **Add**, **Edit**, **Remove** and reorder your own:
  - *Text style:* this text always gets a colour, a background, a size, bold, italic, underline or strikethrough.
  - *Label:* `#keyword` / `[[keyword]]` becomes a grey, red, yellow, green or blue label.
  - *Panel:* a line starting with `keyword:` becomes an info, note, tip or warning panel.

  Each style editor shows a live preview.
- **Edit All as Text...** shows all rules as text, one per line, to copy between computers or change many at once:

```
panel warning Open question     a line "Open question: ..." becomes a warning panel
tag red risk                    #risk or [[risk]] becomes a red label
bold Description:               this text is always bold
style color=#bf2600 background=#ffebe6 size=120% bold italic Deadline
token variable color=#6554c0 italic   how {variable} looks; also table and constant
heading 2 color=#0052cc size=120%     how headings of a level (1-4) look
sql background=#f4f5f7 theme=midnight linenumbers
exclude label draft             leave out what carries #draft
hide property internal*         never print these properties
language cs                     fixed texts of the output in Czech
text contents = Table of contents   replace one fixed text
page description picture elements   sections of a view's page, in this order
entry description relations     parts of an element's description, in this order
pdf landscape off               no landscape pages in the PDF; also pdf cover off, pdf contents off
html single-file                one self-contained HTML file per page, see "Single-file HTML"
assets Files                    the folder assets are read from (default: Assets)
defaults off                    in documentation.rules: without the built-in panels, labels and bold texts
jira https://jira.example.com/browse/   work packages named like a ticket link to it
type style haf                  types as «Process»Pay
workpackage one-page            a work package's export is one page
structure microservices         pages by microservice, see "Structure by microservice"
```

**HaF look:** `type style haf` also switches the pages to HaF's look: thin grey lines between parts and elements,
a 20px title, HaF's colours for `{variable}`, `'CONSTANT'` and `[table x]`, SQL and plain code in a light box
(keywords bold and blue at the start of a line), compact tables, `<#>` notes as a plain box (`NOTE:` panels stay
coloured), nesting tags as grey labels at the left edge, one paragraph per line of a description and
`View name – Documentation` as the browser tab title. Element headings show the type small and grey in front of the name, the contents are numbered (the print order) and every entry jumps within the page, the page says how many elements it describes (*4 elements*), elements named in a description are blue monospace objects (`«Process»Pay`, linked to their Confluence page or ticket where they have one), section titles such as *Input parameters* are bold italic lines, and the `confluenceUrl` property is not printed. A `token` rule still sets its own colours.

**Project rules:** put the same text in a file `documentation.rules` next to the model's `.archimate` file and every
export of that model uses it instead of the preferences, on every computer and in CI (order: project file, then
preferences, then the built-in defaults). The file adds to the built-in rules (the `INFO:`... panels, the `#risk`...
labels, `Description:` and `Technically:` in bold), so it only needs your own lines, and a line for the same keyword
replaces the built-in one; a line `defaults off` makes the file hold all its rules itself. **Save as Project
Rules...** writes the current list there for an open, saved model, starting with `defaults off` when the list leaves
out a built-in rule. An invalid file fails the export and names the file and line; it never falls back to other rules.

**Leaving things out:** a property `doc:exclude` (any value but `false`) on a view, element, relationship or folder
leaves it out of every export (a folder: everything in it), pictures included; links to it become plain text. The rule
line `exclude label draft` does the same for everything whose description carries `#draft`, and `hide property key`
(repeatable, case-insensitive, `*` at the end matches any ending) never prints properties with that key. The `doc:`
properties are never printed. What you select directly is still exported, and the final message says how many objects
the rules left out.

**Language:** the fixed texts of the output are English; the rule line `language cs` prints them in Czech, and
`text contents = Table of contents` replaces any single one (keys: `contents`, `elements`, `notes`, `related-views`, `other-related-elements`, `changed-elements`, `work-packages`, `property`, `value`, `relationship`, `element`, `description`, `views`, `part-of`, `contains`, `labels`, `group`, `elements-not-in-any-view`, `selected-elements`, `other-pages`, `defined-in`, `shared`, `elements-a-z`, `elements-by-type`, `search`, `nothing-found`, `view`, `page`, `page-of`, `generated`, `missing-asset`, `documentation`, `unsupported-asset`, `missing-reference`, `name`, `token`, `used-in`, `tables-index`, `variables-index`, `constants-index`, `changes-since`, `changes-summary`, `changes-none`, `added`, `changed`, `removed`, `before`, `after`, `new`, `triggers`, `triggered-by`, `used-by`, `uses`, `composed-of`, `part-of-whole`, `provides`, `provided-by`, `publishes`, `published-by`, `generates`, `generated-by`, `implements`, `implemented-by`, `associated-with`, `realizes`, `realized-by`, `influences`, `influenced-by`, `flows-to`, `flows-from`, `access-from`, `access-into`, `read-by`, `written-by`, `read-written-by`, `role-and-higher`, `role-only`, `recursive-reference`, `input-parameters`, `output`, `request`, `response`).

**Page template:** `page description contents picture properties notes related elements` gives the sections of a
view's page to print, in that order (leave one out and it is not printed), and `entry description properties relations
views workpackages other` does the same for the parts of an element's description. Without the lines the order is as
shown. Unknown names are errors.

Confluence keeps text colour, bold, italic, underline, strikethrough and smaller text. It doesn't keep every
background or larger size in every version, and the style editors say so where it matters.

## Assets: pictures and files

Keep pictures and documents in a folder called `Assets` next to the `.archimate` file (subfolders are fine) and put
them into the documentation from any description, note or property value.

**The easy way:** right-click an element, relationship, view, note or the model (in the Models tree or in a view),
choose **Documentation > Add Asset...**, and pick one or more files.
- Files from elsewhere are copied into `Assets`, which is created if it's missing. The same file picked again is
  reused; a different file with the same name gets `-2`.
- A `[[asset:...]]` line per file is added at the end of the description.
- **Undo** removes the lines; the copied files stay.
- The model has to be saved first, so the plugin knows where `Assets` is.

**By hand:**

| Write | Result |
|-------|--------|
| `[[asset:procesy/sjednani.png]]` | the picture, shown in the text |
| `[[asset:procesy/sjednani.png\|Průběh sjednání]]` | the same, with that alternative text |
| `[[asset:smlouvy/SLA 2026.pdf\|the SLA]]` | a link "the SLA" that opens the file |
| `asset:sazebnik.csv` | short form, for names without spaces |

Large pictures are shown smaller, keeping their proportions: in the PDF a picture is never wider or taller than a
page (the pictures of views too), and on HTML and Confluence pages a very tall picture is shown at most about 860
pixels high; click it to see it at full size.

A file name alone is enough when only one file in `Assets` has it; otherwise use its path inside `Assets`. A file
directly in `Assets` has its name as its path, so `readme.txt` means `Assets/readme.txt` even when a subfolder has
another `readme.txt` (that one is `dup/readme.txt`). Case and `/` or `\` don't matter. PNG, JPEG, GIF, BMP and SVG
are pictures; anything else is a file to open.

**Every export carries its own copies,** so you can zip, mail or move the export folder without breaking anything:

- **HTML:** in `html/assets/`.
- **PDF:** pictures are drawn into the PDF. Other files (and SVG, which the PDF can't draw) are links to the copy
  in `assets/` next to the PDF, which every PDF viewer opens, including Edge and Chrome. The files are also stored
  inside the PDF as attachments, so a PDF sent on its own still carries them (open them from the attachments list of
  Acrobat, Firefox and other viewers that have one).
- **Confluence:** as attachments of the page.

A reference that finds no file shows in red as *[missing asset: name]* on its page and is listed when the export
finishes (on the command line, as errors). Only files really inside `Assets` are used: a link from there to a file
elsewhere, or an `Assets` folder that is itself a link, is ignored and reported. That way a model shared with you
can't pull other files from your computer into an export.

`<ass>path</ass>` works like `[[asset:path]]` and may be broken over lines (they are joined). A web address in it is a
link, or a picture when it ends in `.png`, `.jpg`, `.jpeg`, `.gif`, `.bmp` or `.svg` (a query string is ignored). An
absolute path, or one that leaves the folder with `..`, shows in red as *[Unsupported asset: path]* and is reported
like a missing asset.

A web picture shows on the HTML and Confluence pages; the Documentation Preview and the PDF link to it instead, so
nothing is fetched from the web while you work or export.

**Another folder:** the rule line `assets <folder>` (relative to the model file's folder; in quotes when it has
spaces) says where assets are read from instead of `Assets`; Add Asset copies there too. The folder must be inside the
model's folder, since the rules file travels with the model. On the command line `--documentation.assets <folder>`
overrides it and may name any folder, absolute too.

## Confluence

The Confluence export is ready-made pages in Confluence's storage format: links between pages and to elements,
panels, labels, code blocks, pictures and assets as attachments. The plugin uploads them itself, to Confluence Data
Center / Server:

1. **Preferences > Documentation Export > Confluence**: the address, your user name and password (**Test
   Connection** checks them). With the user name empty, the password is a personal access token. The password is kept
   in Eclipse's secure storage, not with the other settings.
2. In the export dialog, tick **Confluence pages** and **Upload to Confluence under:**, and **Choose...** where: give
   the **Space key** (as in the space's address, `ARCH` in `/display/ARCH/`; the last ones used are in the list) and
   **Open**. Only that space is read, never all of Confluence. Its page tree opens as you expand it; choose a page to
   put the export under, or the space for its top. The choice is remembered, the tick is not.
3. When the export is written, its pages are uploaded; the message at the end has **Open in Confluence**. A failed
   upload leaves the export on disk as it is, says which page and step failed and what Confluence answered, and can
   simply be done again: the pages it made are found and finished. Pages with the export's titles elsewhere in the
   space are only taken over (updated and moved under the chosen page) when you say so.

The export also comes with a script that does the same (Python 3.8+, no packages needed), for a pipeline:

```bash
CONFLUENCE_TOKEN=<personal access token> python <model>/confluence/upload_to_confluence.py --url https://confluence.example.com --space ARCH
```

- `--parent "Existing page"` puts the pages under an existing page.
- Without a token, it uses `CONFLUENCE_USER` and `CONFLUENCE_PASSWORD`.
- Views in folders go under a page per folder, as in the Models tree.
- Pages are matched by title. Existing ones get a new version, so you can upload the same export again after
  changes.
- A page has the title of its view, element or folder, without the model name: a view *[microservice] Hello* is
  the page *[microservice] Hello*. Titles are unique in a Confluence space, so a page of that title already in the
  space is the one updated (and moved under the chosen page); two pages of one export with the same title get
  " (2)".
- The pictures of views are plain pictures there: clicking an element in them leads nowhere (it does in the HTML
  pages and the PDF).

## Export profiles

An export is set up by hand: what to select, which formats, which folder. A **profile** is a named set-up kept with
the model, so everyone and the command line export the same. It is a rule line in `documentation.rules`:

```text
profile developers folders=Views/Sales,Views/Claims formats=html,pdf exclude=#internal hide=cost* language=en output=docs/dev publish
profile "Sales team" views="Order flow",Overview output=docs/sales
```

| Setting | Meaning |
|---------|---------|
| `folders=` `views=` `workpackages=` | what to export, comma separated, as on the command line; none: the whole model. Work packages cannot be combined with folders or views |
| `formats=` | `html`, `pdf`, `confluence`, `markdown` |
| `exclude=` | more labels to leave out, on top of the `exclude label` lines |
| `hide=` | more property keys never to print (`*` at the end matches any ending) |
| `language=` | `en` or `cs` |
| `output=` | the export folder; relative to the folder of the model file unless absolute. The export goes straight into it, without a subfolder |
| `publish` | the export is published, see [Publishing](#publishing-what-the-readers-have) |

Names and values with spaces are quoted. A mistake is reported with the file and line, like the other rule lines, and so
is a folder or view that does not exist, when the export runs.

In Archi, the export dialog has a **Profile** list ("(none)" first). Choosing one fills in and locks what the profile
sets. The context menu of the model has **Documentation > Export with Profile**, with one entry per profile; it runs the profile without
the dialog (what the profile does not set comes from the last export dialog), and replaces the files in the folder.
On the command line: `--documentation.profile <name>`; `--documentation.folder` is then optional when the profile has
`output=`, and any option given explicitly overrides the profile's setting.

## Catalogs

A catalog is a page with a table of the elements of one type. A rule line adds it to exports of the whole model:

```text
catalog "Applications" type=Application Component|Application Service folder=Application/Core columns=name,Owner,description
```

| Setting | Meaning |
|---------|---------|
| the title (quoted) | the title of the page |
| `type=` | the element types as the export prints them (`Application Component`); `*` at the end matches any ending (`Application*`); several are separated by `|` |
| `folder=` | optional: only elements in this model folder and below, a path like `Application/Core` |
| `columns=` | `name` (links to the element's description), `description` (its first paragraph), or a property key |

There is one row per described element, sorted by name. The page is listed on the overview page. A catalog without
any row is left out, and the message at the end of the export says so. Catalogs are not part of exports of selected
views, folders or work packages.

## Data usage index

Descriptions mark database tables as `[ORDERS]`, variables as `{client_id}` and constants as `'ACTIVE'` (see
[Formatting descriptions](#formatting-descriptions)). A rule line adds a page to exports of the whole model that lists
every one of them:

```text
index tables
index variables
index constants
```

The page lists each token once, sorted by name, with links to where it is used: the descriptions, notes and property
values of the views, elements and relationships. Upper and lower case count as the same token. The tokens are found
the way the text is coloured, so the index never disagrees with the pages. In an SQL block only a table written as
`[ORDERS]` counts. An index that finds nothing is left out, and the message at the end of the export says so. Without
the lines nothing changes.

## Command line

For CI and scheduled documentation builds, through Archi's command line:

```bash
Archi -application com.archimatetool.commandline.app -consoleLog -nosplash \
  --loadModel model.archimate --documentation.folder out [--documentation.formats html,pdf,confluence,markdown]
```

This exports the whole model; formats default to HTML, PDF and Confluence (add `markdown` to get Markdown too). Missing assets are logged as errors. More options:

| `--documentation.workPackages KEY[,KEY]` | only these work packages: names, or the ticket key a name starts with (`RBWDP-20025`) |
| `--documentation.views a,b` | only these views: names or ids |
| `--documentation.folders Views/Sales` | only the views and elements in these folders (paths from the top folder) |
| `--documentation.elements a,b` | only these elements (names or ids), on the "Selected elements" page; combinable with views and folders |
| `--documentation.single-file` | HTML as one self-contained file per page, see [Single-file HTML](#single-file-html) (rule: `html single-file`) |
| `--documentation.rules file` | formatting rules from this file, instead of `documentation.rules` next to the model |
| `--documentation.profile name` | export as this profile of the rules says, see [Export profiles](#export-profiles); `--documentation.folder` is then optional, explicit options win |
| `--documentation.check` | print what is missing or wrong in the documentation, see [Check Documentation](#check-documentation); with `--documentation.strict`, findings fail the run |
| `--documentation.assets folder` | read assets from this folder (relative to the model's folder, or absolute), instead of the `assets` rule |
| `--documentation.strict` | missing assets also fail the run (unknown names always do) |
| `--documentation.publish` | note this export as the published documentation, in `documentation.published` next to the model |

Views, folders and elements can be combined; work packages are a run of their own. A name that matches nothing (or a
view or element name that matches several) is an error that lists what was not found. Without `--documentation.folder`
(and no `output=` in the profile) the export goes to the environment variable `HAF_OUT_DIR` (another with `--documentation.folder-variable NAME`), else a new folder `documentation-...` in the temporary folder;
the log says which. A failing run prints its message and exits with code 1 without any error dialog, with or without
Archi's `--abortOnException`; so does a run whose output folder lacks what the formats promise (`html/index.html`, the
PDF, `confluence/manifest.json`, `markdown/index.md`). The model's `documentation.rules` file is used automatically; an invalid one fails
the run.

### Single-file HTML

With `html single-file` in the rules (or `--documentation.single-file`) the HTML format writes one self-contained file
per page, with the same names: the style sheet is inside, views and image assets are `data:` pictures, and there is no
sidebar, search or script (each page links to the first page and the two indexes instead). Other assets stay files in
`html/assets/`, so keep that folder next to the pages. Links between pages stay relative.

## For developers

Needs JDK 21 and a local Archi installation (its jars are the compile target; default `E:/Archi`, override with
`-ParchiHome=...` or in `gradle.properties`).

The plugin is compiled for Java 11 (`--release 11`), the Java of Archi 4.9, and uses only Archi and Eclipse API that
every Archi from 4.9 to 5.10 has, so one build serves them all. The PDF library (openhtmltopdf, PDFBox) is Java 8
bytecode and travels inside the plugin in `lib/`.

| Path | Content |
|------|---------|
| `core/` | Pure Java engine, no Eclipse: document model and assets (`doc`), keyword formatting (`text`), HTML / PDF / Confluence rendering (`render`) |
| `plugin/` | Archi/Eclipse plugin: menus, export dialog, documentation preview, print order, work packages, model tree marks, add asset, preferences, command line provider |
| `sample/` | A sample model to try the export on, with its `Assets` folder and a work package |

```bash
just test        # core and plugin tests (plugin tests run headless on the Archi model jars)
just plugin      # build/dist/documentationArchi-<version>.archiplugin
just install     # copy the plugin into your Archi dropins folder (close Archi first, then start it again)
just check       # everything: tests + plugin
```

CI builds and tests `core` on Linux, Windows and macOS, and builds and tests the plugin on Linux against a pinned Archi
(5.11.0); the built `.archiplugin` is kept as a workflow artifact. Archi 4.9 keeps its settings and dropins in `Archi4`:
`gradlew :plugin:installDev -ParchiData=Archi4`.

**From issue to release:**

1. Assigning an issue creates its branch from `main` (`fix/35-...` for a bug, `docs/...` for documentation, otherwise
   `feat/...`), links it to the issue and comments the `git switch` command. For an issue assigned earlier, run the
   *Issue branch* workflow by hand.
2. The pull request says `Closes #<issue>`. A `release:patch`, `release:minor` or `release:major` label releases a new
   version when it is merged; the *Release* check on the PR shows which version. Its `## Release notes` section
   becomes the release notes (without it, GitHub generates them from the merged PRs).
3. Merging builds and tests the plugin, commits the new version in `gradle.properties` to `main`, tags `v<version>`
   and publishes the release with the `.archiplugin`. A PR that raised `gradle.properties` itself releases that version,
   label or not. Without either, nothing is released; the *Release* workflow can also be run by hand on `main`.

**Windows: don't use PowerShell 7 from the Microsoft Store for `just install` or to start Archi.** Store apps run in a
sandbox that redirects writes to `%APPDATA%` (where Archi keeps dropins and settings) to a private copy, so Archi
would never see the plugin. Use Git Bash, cmd, Windows PowerShell, or PowerShell 7 installed with winget/MSI.

## License

MIT. The bundled libraries keep their own licenses (openhtmltopdf: LGPL 2.1, PDFBox and Commons Logging: Apache 2.0),
see `NOTICE`.
