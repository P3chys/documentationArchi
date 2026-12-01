# Usage: awk -f release-notes.awk pr-body.md
# Prints the "## Release notes" section of a pull request description: the lines after that heading, up to the next
# heading of level 2 or 1. Lines inside fenced code blocks (``` or ~~~, of any length) never end it, so an example
# that shows Markdown with its own "## " headings stays whole.

# the fence that opens or closes a code block on this line, "" for none: its character repeated, as long as written
function fence(line) {
    if (match(line, /^ *(```+|~~~+)/)) {
        line = substr(line, RSTART, RLENGTH)
        sub(/^ */, "", line)
        return line
    }
    return ""
}

{
    sub(/\r$/, "")
    f = fence($0)
    if (open != "") {
        # closed by a fence of the same character, at least as long, with nothing after it
        if (f != "" && substr(f, 1, 1) == substr(open, 1, 1) && length(f) >= length(open) && $0 ~ /^ *(```+|~~~+) *$/) {
            open = ""
        }
        if (in_section) print
        next
    }
    if (f != "") {
        open = f
        if (in_section) print
        next
    }
    if ($0 ~ /^##?[ \t]/) {
        if (in_section) exit
        if ($0 ~ /^##[ \t]+Release notes/) { in_section = 1; next }
    }
    if (in_section) print
}
