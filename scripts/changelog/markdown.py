"""Splitting a changelog into versions, ### headings, list items and summary paragraphs."""

from __future__ import annotations

import re
from dataclasses import dataclass

from .config import CHANGELOG, SEMVER

# A version's heading: ## **[1.2.0] - 2026-11-30**, or the same without the bold.
VERSION_HEADING = re.compile(
    rf"^## (?:\*\*)?\[(?P<version>{SEMVER})\] - (?P<date>\d{{4}}-\d{{2}}-\d{{2}})(?:\*\*)?\s*$"
)
# The hidden comment that ends each entry the script writes.
MARKER_PATTERN = re.compile(r" <!-- [0-9a-f]{7,40} -->$")
# An entry the script wrote: one ending in the marker, or in the commit link that earlier versions used.
GENERATED_PATTERN = re.compile(
    r"^- .*(?: <!-- [0-9a-f]{7,40} -->| \(\[[0-9a-f]{7}\]\(\S+/commit/[0-9a-f]{40}\)\))$"
)
LIST_ITEM_PATTERN = re.compile(r"^(?:[-*+]|\d+[.)]) ")
# A Markdown link definition, such as [Unreleased]: https://...; earlier versions wrote these.
LINK_PATTERN = re.compile(r"^\[(?P<name>[^\]]+)\]: \S+\s*$")


class ChangelogError(Exception):
    """The changelog can't be updated or read as asked; the message says why."""


@dataclass
class Section:
    """The body of one version in the changelog, split into its parts."""

    lists: dict[str, list[str]]
    """The list lines under each ### heading, in the order the headings appear."""

    summary: list[list[str]]
    """The paragraphs that aren't lists, wherever they were, in order."""


def strip_marker(line: str) -> str:
    """
    Returns a line without the hidden comment that marks a generated entry.

    :param line: the line
    """
    return MARKER_PATTERN.sub("", line)


def strip_link_definitions(lines: list[str]) -> list[str]:
    """
    Returns the changelog lines without the version links at the bottom, which earlier versions of the
    script wrote, and without trailing blank lines. Other link definitions are kept.

    :param lines: the changelog's lines
    """
    lines = list(lines)
    kept: list[str] = []
    while lines and (LINK_PATTERN.match(lines[-1]) or not lines[-1].strip()):
        line = lines.pop()
        match = LINK_PATTERN.match(line)
        if match is not None and match["name"] != "Unreleased" and not re.fullmatch(SEMVER, match["name"]):
            kept.insert(0, line)
    if kept:
        lines += [""] + kept
    return lines


def section_end(lines: list[str], start: int) -> int:
    """
    Returns where the version whose heading is at a line ends: the next ## heading, or the end.

    :param lines: the changelog's lines
    :param start: the index of the version's ## heading
    """
    end = start + 1
    while end < len(lines) and not lines[end].startswith("## "):
        end += 1
    return end


def find_version(text: str, version: str) -> tuple[str, list[str]]:
    """
    Returns a released version's date and the body under its heading.

    :param text: the whole changelog
    :param version: the version, such as 1.2.0
    :raises ChangelogError: if the changelog has no such version
    """
    lines = strip_link_definitions(text.splitlines())
    for index, line in enumerate(lines):
        match = VERSION_HEADING.match(line)
        if match is not None and match["version"] == version:
            return match["date"], lines[index + 1 : section_end(lines, index)]
    raise ChangelogError(f"{CHANGELOG} has no section for {version}. Run --release {version} first.")


def paragraphs(lines: list[str]) -> list[list[str]]:
    """
    Splits lines into paragraphs at the blank lines.

    :param lines: the lines to split
    """
    result: list[list[str]] = []
    current: list[str] = []
    for line in lines + [""]:
        if line.strip():
            current.append(line)
        elif current:
            result.append(current)
            current = []
    return result


def is_list(paragraph: list[str]) -> bool:
    """
    Tells whether a paragraph is a list: it starts with a bullet or number, or is indented under one.

    :param paragraph: the paragraph's lines
    """
    return LIST_ITEM_PATTERN.match(paragraph[0]) is not None or paragraph[0][0].isspace()


def parse_section(body: list[str]) -> Section:
    """
    Splits a version's body into the lists under each heading and the summary paragraphs.

    :param body: the lines under the version's ## heading
    """
    by_heading: dict[str | None, list[str]] = {None: []}
    heading: str | None = None
    for line in body:
        if line.startswith("### "):
            heading = line.removeprefix("### ").strip()
            by_heading.setdefault(heading, [])
        else:
            by_heading[heading].append(line)

    section = Section(lists={}, summary=[])
    for heading, lines in by_heading.items():
        for paragraph in paragraphs(lines):
            if heading is not None and is_list(paragraph):
                section.lists.setdefault(heading, []).extend(paragraph)
            else:
                section.summary.append(paragraph)
    return section


def list_items(lines: list[str]) -> list[list[str]]:
    """
    Splits list lines into items: each bullet with the indented lines that continue it.

    :param lines: the lines of a list
    """
    items: list[list[str]] = []
    for line in lines:
        if LIST_ITEM_PATTERN.match(line) or not items:
            items.append([line])
        else:
            items[-1].append(line)
    return items
