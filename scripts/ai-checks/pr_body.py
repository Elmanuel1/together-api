"""Reads the parts of a pull request description."""
import itertools
import re
from dataclasses import dataclass

ICONS = "✅❌⚠⏳👀🙋🟢🟡🔴"
REPORTS = ("Requirements", "Journeys", "Tests", "Staging verification")
RESULTS = ("Verdict", "Result", "Status")
TITLES = ("Requirement", "Journey", "Test case", "Case", "Scenario", "Flow", "What it proves")
CASE = {*TITLES, "#", "ID", "Test", "Result", "Verdict"}  # a stage table with one of these columns lists cases
ID = r"[A-Z][A-Z\d]*(?:-[A-Z\d]+)*-\d+[a-z]?"
MARKS = r"[\s\[\]*_`()]*"
# One ID and nothing else, so no way to write a list or a range is read as one. "QF-2-4" is a range: a middle part has a letter or is a year.
ONE_ID = re.compile(rf"{MARKS}([A-Z][A-Z\d]*(?:-(?:20\d\d|\d*[A-Z][A-Z\d]*))*-\d+[a-z]?){MARKS}")
# A code block opens with three or more backticks or tildes, maybe a space, then its language, and closes only with
# the same character at least as many times, so a block can show another. Groups: fence, its character, language, code.
FENCE = re.compile(r"^((`|~)\2{2,})[ \t]*(\w*)[^\n]*\n(.*?)^\1\2*[ \t]*$", re.M | re.S)
PASSED = re.compile(r"\W*(?:\d+ (?:tests? |cases? )?)?(PASS|PASSED|APPROVE)\b", re.I)
# Any case, where it opens the result. After a pass only a count or a capital: "PASS, fails without the fix" is a pass.
FAILED = re.compile(r"(?i:\W*FAIL(?:ED|S|URES?|ING)?\b)|.*(?:\bFAIL(?:ED|S|URES?|ING)?\b|REQUEST_CHANGES|(?i:\b[1-9]\d* (?:\w+ )?fail(?:ed|s|ures?|ing)\b))", re.S)
# "12 PASSED, 0 FAILED" or "FAILED: 0": a count of no failures. The zero stands alone: at the start, after a pass count,
# or after a comma, colon, semicolon, slash or bracket.
NO_FAILURES = re.compile(r"(?i)(^|[,:;/(\[]\s*|\bpass(?:ed)?\s+)0 (?:tests? |cases? )?fail(?:ed|s|ures?|ing)\b|\bfail(?:ed|s|ures?|ing)\s*[:=]\s*0\b(?![.\d])")
NOT_RUN = re.compile(r"\W*(NOT (IN SCOPE|IN THIS PR|TESTED|EXERCISED|RUN|APPLICABLE)|N/A|SKIPPED|OUT OF SCOPE)\b", re.I)
# Only these excuse a requirement or a journey from passing.
OUT_OF_SCOPE = re.compile(r"\W*(NOT (IN SCOPE|IN THIS PR|APPLICABLE)|OUT OF SCOPE|N/A)\b", re.I)
USER_OK = re.compile(r"\(user OK \d{4}-\d{2}-\d{2}\)", re.I)
EMPTY = re.compile(r"(n/?a|not (applicable|needed|relevant|required)|none|no|yes|done|todo|tbd|pending|<[^>]*>|-)?\W*", re.I)


def clean(body):
    """The description without comments and status icons, so "✅ PASS" reads as "PASS"."""
    text = re.sub(r"<!--.*?-->", "", body or "", flags=re.S).replace("\r", "")
    for icon, word in (("✅", "PASS"), ("❌", "FAIL")):  # an icon that is the whole cell
        text = re.sub(rf"\|[ \t]*{icon}\ufe0f?[ \t]*(?=\|)", f"| {word} ", text)
    return re.sub(rf"[{ICONS}]\ufe0f?[ \t]*", "", text)


def section(body, name):
    # The heading may carry the verdict itself: "## Staging verification: FAIL".
    # A "## " line inside a code block, such as a shell comment, does not end the section.
    hidden = FENCE.sub(lambda block: re.sub(r"(?m)^#", " ", block[0]), body)
    # Only this heading, alone or with its verdict: "## Requirements met" is not "## Requirements".
    found = re.search(rf"^## {re.escape(name)}(?=[ \t]*(?::|$)).*?(?=^## |\Z)", hidden, re.M | re.S)
    return body[found.start() + len(f"## {name}"):found.end()] if found else ""


def table(text, columns=()):
    """The rows of the first table, or of the first one whose header starts with these columns."""
    # A table inside a code block is an example, not an answer.
    lines = iter(FENCE.sub("", text).splitlines())
    rows = []
    for line in lines:
        if line.strip().startswith("|") and split(line)[:len(columns)] == list(columns):
            rows = [split(row) for row in itertools.takewhile(lambda row: row.strip().startswith("|"), lines)]
            break
    return [row for row in rows[1:] if len(row) >= len(columns)]


def tables(text):
    """Each table with a header, as a list of its rows by column name."""
    for _, lines in itertools.groupby(FENCE.sub("", text).splitlines(), lambda line: line.strip().startswith("|")):
        header, *rows = [split(line) for line in lines]
        # Below the header comes the line of dashes. A line of text outside a table has neither.
        if len(header) > 1:
            yield [dict(zip(header, [*row, *[""] * len(header)])) for row in rows[1:]]


@dataclass(frozen=True)
class Case:
    """One requirement, journey, test or stage case, and how the author says it ended."""
    name: str
    said: str
    outcome: str             # passed, failed, idle (not run, not in scope) or unclear
    record: dict


def outcome(said, idle=NOT_RUN):
    if idle.match(said):
        return "idle"
    if FAILED.match(NO_FAILURES.sub(r"\1", said)):
        return "failed"
    return "passed" if PASSED.match(said) else "unclear"


def as_case(record, report):
    said = [record[column] for column in RESULTS if record.get(column)]
    # A table can hold both what came back ("200") and the verdict on it: the one that reads as a verdict counts.
    chosen = next((text for text in said if outcome(text) != "unclear"), said[0] if said else "")
    return Case(record.get("ID") or next(iter(record.values())), chosen, outcome(chosen, OUT_OF_SCOPE if report in ("Requirements", "Journeys") else NOT_RUN), record)


def cases(body, report):
    """The cases in one of the REPORTS. A proof can hold a table of its own, which is not one of cases."""
    text = FENCE.sub("", section(body, report))
    if report == "Staging verification" and names(body):
        text = re.sub(rf"^### {heading(body)}:.*?(?=^#{{1,3}} |\Z)", "", text, flags=re.M | re.S)
    found = [[as_case(record, report) for record in rows if set(RESULTS) & set(record)] for rows in tables(text)]
    # Another table of the stage report, such as the migrations applied, has a status too, but no cases and no verdict.
    return [case for rows in found if report != "Staging verification" or any(case.outcome != "unclear" or CASE & set(case.record) for case in rows)
            for case in rows]


def names(body):
    return [case.name for report in ("Requirements", "Journeys") for case in cases(body, report)]


def requirement(record):
    """The ID of the one requirement a row is about, or "" when the cell says more than that before a colon."""
    column = next((name for name in record if re.search(r"\bID\b", name)), None)
    cell = re.sub(r"\]\([^)]*\)", "]", record[column] if column else next(iter(record.values()), ""))
    if column:  # it can put the plan's name first: "quote-forms QF-2"
        cell = re.sub(rf"^{MARKS}[a-z][\w-]*:?\s", "", cell)
    found = ONE_ID.fullmatch(cell.split(":")[0])
    return found[1] if found else ""


def heading(body):
    """A pattern for the names a proof's heading can carry: "QF-2, QF-3", or whatever the tables of requirements and journeys call them."""
    name = "|".join([*map(re.escape, sorted(names(body), key=len, reverse=True)), ID])
    return rf"(?:{name})(?:, (?:{name}))*"


def split(line):
    cells = re.split(r"(?<!\\)\|", line.strip().removeprefix("|").removesuffix("|"))
    # `review` as a whole cell reads as review; code inside a sentence keeps its marks.
    return [re.sub(r"^`([^`]*)`$", r"\1", cell.strip()).replace("\\|", "|") for cell in cells]




def skill_rows(body):
    return {row[0].removeprefix("tosspaper:"): row[2] for row in table(section(body, "Skills")) if len(row) >= 3}


def review_skipped(rows):
    return rows.get("review", "").lower().startswith("not used:")


def was_reviewed(body, findings):
    """The change calls for review and the author did not skip it, so every review check needs its result."""
    return not review_skipped(skill_rows(body)) and any(finding.skill == "review" and finding.verdict != "REVIEW" for finding in findings)
