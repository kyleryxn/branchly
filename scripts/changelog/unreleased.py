"""Rebuilding the [Unreleased] section from Git, and releasing it."""

from __future__ import annotations

import datetime

from .commits import Commit, commits_between
from .config import CHANGELOG, HEADING_ORDER, UNRELEASED_HEADING
from .git import latest_tag
from .markdown import (
    GENERATED_PATTERN,
    ChangelogError,
    Section,
    list_items,
    parse_section,
    section_end,
    strip_link_definitions,
    strip_marker,
)


def split_changelog(text: str) -> tuple[list[str], list[str], list[str]]:
    """
    Splits the changelog into the part up to the [Unreleased] heading, the body under it, and the
    released versions after it.

    :param text: the whole changelog
    :raises ChangelogError: if there's no [Unreleased] heading
    """
    lines = strip_link_definitions(text.splitlines())
    try:
        start = lines.index(UNRELEASED_HEADING)
    except ValueError:
        raise ChangelogError(f"{CHANGELOG} has no '{UNRELEASED_HEADING}' heading to update.") from None
    end = section_end(lines, start)
    return lines[: start + 1], lines[start + 1 : end], lines[end:]


def ordered_headings(headings: list[str]) -> list[str]:
    """
    Returns the template's headings in order, followed by any other headings, in the order given.

    :param headings: the headings in use
    """
    return [*HEADING_ORDER, *(heading for heading in headings if heading not in HEADING_ORDER)]


def hand_written(commits: list[Commit], section: Section) -> dict[str, list[str]]:
    """
    Returns the list lines under each heading that the script didn't write.

    A bullet without the hidden comment that reads exactly like a commit's entry is taken to be that
    entry with its comment deleted, so it's replaced rather than listed twice.

    :param commits: the commits whose entries are being rebuilt
    :param section: the version's current body
    """
    commit_texts = {commit.text() for commit in commits}

    def is_generated(item: list[str]) -> bool:
        """Tells whether a list item is a commit entry, with or without its hidden comment."""
        return GENERATED_PATTERN.match(item[0]) is not None or (len(item) == 1 and item[0] in commit_texts)

    return {
        heading: [line for item in list_items(lines) if not is_generated(item) for line in item]
        for heading, lines in section.lists.items()
    }


def render_body(commits: list[Commit], section: Section) -> list[str]:
    """
    Returns a version's body: one ### heading per kind of change that has entries, with the hand-written
    bullets first and the commits, breaking ones first, after; then the summary paragraphs.

    :param commits: the commits in the version, newest first
    :param section: the version's current body, whose hand-written lines are kept
    """
    manual = hand_written(commits, section)

    lines: list[str] = []
    for heading in ordered_headings(list(manual)):
        chosen = sorted(
            (commit for commit in commits if commit.section() == heading),
            key=lambda commit: not commit.breaking,
        )
        notes = manual.get(heading, [])
        if not chosen and not notes:
            continue
        lines.append("")
        lines.append(f"### {heading}")
        lines.extend(notes)
        lines.extend(commit.entry() for commit in chosen)

    for paragraph in section.summary:
        lines.append("")
        lines.extend(paragraph)
    return lines


def update(text: str, release: str | None, today: datetime.date) -> str:
    """
    Returns the changelog with [Unreleased]'s commit entries rebuilt from Git, keeping its hand-written
    lines, and optionally released.

    :param text: the current changelog
    :param release: the version to release, such as 1.2.0, or None to only rebuild [Unreleased]
    :param today: the date to give a release
    :raises ChangelogError: if there's no [Unreleased] heading, or nothing to release
    """
    head, unreleased, released = split_changelog(text)
    body = render_body(commits_between(latest_tag("HEAD"), "HEAD"), parse_section(unreleased))

    if release is not None:
        if not body:
            raise ChangelogError("There's nothing in [Unreleased] to release.")
        # A released section is never rebuilt, so its entries no longer need their hidden comments.
        body = ["", f"## **[{release}] - {today.isoformat()}**", *(strip_marker(line) for line in body)]

    result = head + body
    if released:
        result += [""] + released
    while result and not result[-1].strip():
        result.pop()
    return "\n".join(result) + "\n"
