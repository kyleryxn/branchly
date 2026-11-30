#!/usr/bin/env python3
"""Updates CHANGELOG.md from the Conventional Commit messages in Git, and writes GitHub release notes.

The changelog follows docs/templates/changelog-entry-template.md: a ### heading per kind of change, and
an optional summary paragraph at the end of each version.

The commit entries in [Unreleased] are rebuilt from every commit since the last release tag, so they
always match the history, survive rebases and squashes, and running the script twice changes nothing.
Each one ends in a hidden <!-- hash --> comment, which is how the script knows it wrote the line; it
doesn't show when the Markdown is rendered, and --release removes it. A bullet whose comment was
deleted by hand is still recognized while its text matches the commit's. Everything else is kept:
your own bullets stay under their heading, above the commit entries, and paragraphs that aren't a
list become the summary at the end.
Released sections are never touched.

Which commits make it in, and under which heading, is set by SECTIONS below. Merges, commits that only
change CHANGELOG.md, commits that don't follow <type>(<scope>): <summary>, and types that users don't
notice (refactor, style, test, build, ci, chore) are left out, unless the commit is marked breaking
with ! or a BREAKING CHANGE footer.

The post-commit, post-merge and post-rewrite hooks in .githooks run it with --quiet, so [Unreleased] is
rebuilt after every commit, pull and rebase. Run it by hand to release:

    scripts/update_changelog.py                   rebuild [Unreleased]
    scripts/update_changelog.py --dry-run         print the new changelog instead of writing it
    scripts/update_changelog.py --quiet           rebuild, saying nothing if it's already up to date
    scripts/update_changelog.py --release 1.2.0   move [Unreleased] into 1.2.0, dated today
    scripts/update_changelog.py --notes 1.2.0     print 1.2.0's GitHub release notes

After --release, commit the change, then tag and push it: git tag v1.2.0 && git push origin v1.2.0.
The release workflow (.github/workflows/release.yml) then publishes the release with the --notes text,
laid out as in docs/templates/github/release-template.md.
"""

from __future__ import annotations

import argparse
import datetime
import re
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

# The changelog headings commits go under, and the commit types listed under each.
SECTIONS: dict[str, tuple[str, ...]] = {
    "Added": ("feat",),
    "Changed": ("revert",),
    "Fixed": ("fix",),
    "Documentation": ("docs",),
    "Miscellaneous": ("perf",),
}

# Where a breaking commit goes when its type has no heading of its own, such as refactor!.
BREAKING_SECTION = "Changed"

# Every heading in the changelog template, in its order; ones you write yourself, such as Security, too.
HEADING_ORDER = (
    "Added", "Changed", "Deprecated", "Removed", "Fixed", "Security", "Documentation", "Miscellaneous",
)

# The release notes' headings, and the changelog headings whose entries go under each. Breaking
# entries go under Breaking Changes, whatever their changelog heading; Documentation entries go in the
# notes' own Documentation part.
NOTES_SECTIONS: dict[str, tuple[str, ...]] = {
    "New Features": ("Added",),
    "Enhancements": ("Changed", "Miscellaneous"),
    "Bug Fixes": ("Fixed", "Security"),
    "Breaking Changes": ("Deprecated", "Removed"),
}

# Dependency updates, listed under the notes' Dependencies heading. Dependabot writes these scopes.
DEPENDENCY_SCOPES = ("deps", "deps-dev")

LICENSE_NAME = "GNU General Public License v3.0"
CHANGELOG = "CHANGELOG.md"
TAG_PREFIX = "v"
UNRELEASED_HEADING = "## [Unreleased]"
BREAKING_LABEL = "**Breaking:** "

SEMVER = r"\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?"
COMMIT_PATTERN = re.compile(
    r"^(?P<type>[a-z]+)(?:\((?P<scope>[a-z0-9-]+)\))?(?P<bang>!)?: (?P<summary>.+)$"
)
# A version's heading: ## **[1.2.0] - 2026-11-30**, or the same without the bold.
VERSION_HEADING = re.compile(
    rf"^## (?:\*\*)?\[(?P<version>{SEMVER})\] - (?P<date>\d{{4}}-\d{{2}}-\d{{2}})(?:\*\*)?\s*$"
)
# The hidden comment that ends each entry this script writes.
MARKER_PATTERN = re.compile(r" <!-- [0-9a-f]{7,40} -->$")
# An entry this script wrote: one ending in the marker, or in the commit link that earlier versions used.
GENERATED_PATTERN = re.compile(
    r"^- .*(?: <!-- [0-9a-f]{7,40} -->| \(\[[0-9a-f]{7}\]\(\S+/commit/[0-9a-f]{40}\)\))$"
)
LIST_ITEM_PATTERN = re.compile(r"^(?:[-*+]|\d+[.)]) ")
# A Markdown link definition, such as [Unreleased]: https://...; earlier versions wrote these.
LINK_PATTERN = re.compile(r"^\[(?P<name>[^\]]+)\]: \S+\s*$")

# git log fields are split by the unit separator and records by the record separator, since neither
# can appear in a commit message.
FIELD_SEPARATOR = "\x1f"
RECORD_SEPARATOR = "\x1e"


@dataclass(frozen=True)
class Commit:
    """One Conventional Commit, reduced to what the changelog and release notes show."""

    hash: str
    type: str
    scope: str | None
    summary: str
    breaking: bool

    def section(self) -> str | None:
        """Returns the changelog heading this commit belongs under, or None to leave it out."""
        for heading, types in SECTIONS.items():
            if self.type in types:
                return heading
        if self.breaking:
            return BREAKING_SECTION
        return None

    def sentence(self) -> str:
        """Returns the summary with its first letter capitalized."""
        return self.summary[0].upper() + self.summary[1:]

    def text(self) -> str:
        """Returns the commit as a changelog bullet, without the hidden comment."""
        parts = ["-"]
        if self.breaking:
            parts.append(BREAKING_LABEL.strip())
        if self.scope:
            parts.append(f"**{self.scope}:**")
        parts.append(self.sentence())
        return " ".join(parts)

    def entry(self) -> str:
        """Returns the commit as a changelog bullet, ending in the hidden comment that marks it as generated."""
        return f"{self.text()} <!-- {self.hash[:7]} -->"


@dataclass
class Section:
    """The body of one version in the changelog, split into its parts."""

    lists: dict[str, list[str]]
    """The list lines under each ### heading, in the order the headings appear."""

    summary: list[list[str]]
    """The paragraphs that aren't lists, wherever they were, in order."""


def git(*args: str) -> str:
    """
    Runs a Git command in the current repository and returns its output.

    :param args: the arguments after `git`
    :raises subprocess.CalledProcessError: if Git fails
    """
    result = subprocess.run(["git", *args], check=True, capture_output=True, text=True)
    return result.stdout


def repository_root() -> Path:
    """Returns the top folder of the repository the script is run in."""
    return Path(git("rev-parse", "--show-toplevel").strip())


def latest_tag(revision: str) -> str | None:
    """
    Returns the newest release tag reachable from a revision, or None if there isn't one.

    :param revision: where to look back from, such as HEAD
    """
    try:
        return git("describe", "--tags", "--abbrev=0", f"--match={TAG_PREFIX}[0-9]*", revision).strip()
    except subprocess.CalledProcessError:
        return None


def tag_exists(tag: str) -> bool:
    """
    Tells whether a tag exists in this clone.

    :param tag: the tag, such as v1.2.0
    """
    try:
        git("rev-parse", "--quiet", "--verify", f"refs/tags/{tag}")
        return True
    except subprocess.CalledProcessError:
        return False


def github_url() -> str | None:
    """Returns the repository's GitHub page, from the origin remote, or None if it isn't on GitHub."""
    try:
        remote = git("remote", "get-url", "origin").strip()
    except subprocess.CalledProcessError:
        return None
    match = re.match(r"^(?:git@github\.com:|https://github\.com/)(?P<path>.+?)(?:\.git)?$", remote)
    if match is None:
        return None
    return f"https://github.com/{match['path']}"


def is_breaking(body: str) -> bool:
    """
    Tells whether a commit body has a breaking-change footer.

    :param body: the commit message after the subject line
    """
    return re.search(r"^BREAKING[ -]CHANGE: ", body, re.MULTILINE) is not None


def revision_range(start: str | None, end: str) -> str:
    """
    Returns the git log range for the commits after one revision, up to and including another.

    :param start: the last commit to leave out, such as the previous tag; None for the whole history
    :param end: the last commit to include
    """
    return f"{start}..{end}" if start else end


def commits_between(start: str | None, end: str) -> list[Commit]:
    """
    Returns the Conventional Commits in a range, newest first, skipping merges, commits that only change
    the changelog, and messages that don't follow the format.

    :param start: the last commit to leave out, such as the previous tag; None for the whole history
    :param end: the last commit to include
    """
    log = git(
        "log",
        "--no-merges",
        "--name-only",
        f"--format={RECORD_SEPARATOR}%H{FIELD_SEPARATOR}%s{FIELD_SEPARATOR}%b{FIELD_SEPARATOR}",
        revision_range(start, end),
    )
    commits = []
    for record in log.split(RECORD_SEPARATOR):
        if not record.strip():
            continue
        hash_, subject, body, file_list = record.split(FIELD_SEPARATOR)
        files = [name for name in file_list.splitlines() if name.strip()]
        if files and all(name == CHANGELOG for name in files):
            continue
        match = COMMIT_PATTERN.match(subject)
        if match is None:
            continue
        commits.append(
            Commit(
                hash=hash_,
                type=match["type"],
                scope=match["scope"],
                summary=match["summary"],
                breaking=match["bang"] is not None or is_breaking(body),
            )
        )
    return commits


def contributors_between(start: str | None, end: str) -> list[str]:
    """
    Returns the names of everyone who wrote a commit in a range, alphabetically, leaving out bots.

    :param start: the last commit to leave out, such as the previous tag; None for the whole history
    :param end: the last commit to include
    """
    names = git("log", "--format=%aN", revision_range(start, end)).splitlines()
    return sorted({name for name in names if name and not name.endswith("[bot]")}, key=str.casefold)


def strip_link_definitions(lines: list[str]) -> list[str]:
    """
    Returns the changelog lines without the version links at the bottom, which earlier versions of this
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


def split_changelog(text: str) -> tuple[list[str], list[str], list[str]]:
    """
    Splits the changelog into the part up to the [Unreleased] heading, the body under it, and the
    released versions after it.

    :param text: the whole changelog
    :raises SystemExit: if there's no [Unreleased] heading
    """
    lines = strip_link_definitions(text.splitlines())
    try:
        start = lines.index(UNRELEASED_HEADING)
    except ValueError:
        sys.exit(f"{CHANGELOG} has no '{UNRELEASED_HEADING}' heading to update.")

    end = start + 1
    while end < len(lines) and not lines[end].startswith("## "):
        end += 1
    return lines[: start + 1], lines[start + 1 : end], lines[end:]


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
            is_list = LIST_ITEM_PATTERN.match(paragraph[0]) or paragraph[0][0].isspace()
            if heading is not None and is_list:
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


def ordered_headings(headings: list[str]) -> list[str]:
    """
    Returns the template's headings in order, followed by any other headings, in the order given.

    :param headings: the headings in use
    """
    return [*HEADING_ORDER, *(heading for heading in headings if heading not in HEADING_ORDER)]


def render_body(commits: list[Commit], section: Section) -> list[str]:
    """
    Returns a version's body: one ### heading per kind of change that has entries, with the hand-written
    bullets first and the commits, breaking ones first, after; then the summary paragraphs.

    A bullet without the hidden comment that reads exactly like a commit's entry is taken to be that
    entry with its comment deleted, so it's replaced rather than listed twice.

    :param commits: the commits in the version, newest first
    :param section: the version's current body, whose hand-written lines are kept
    """
    commit_texts = {commit.text() for commit in commits}

    def is_generated(item: list[str]) -> bool:
        """Tells whether a list item is a commit entry, with or without its hidden comment."""
        return GENERATED_PATTERN.match(item[0]) is not None or (len(item) == 1 and item[0] in commit_texts)

    manual = {
        heading: [line for item in list_items(lines) if not is_generated(item) for line in item]
        for heading, lines in section.lists.items()
    }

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
    """
    head, unreleased, released = split_changelog(text)
    body = render_body(commits_between(latest_tag("HEAD"), "HEAD"), parse_section(unreleased))

    if release is not None:
        if not body:
            sys.exit("There's nothing in [Unreleased] to release.")
        # A released section is never rebuilt, so its entries no longer need their hidden comments.
        body = ["", f"## **[{release}] - {today.isoformat()}**", *(MARKER_PATTERN.sub("", line) for line in body)]

    result = head + body
    if released:
        result += [""] + released
    while result and not result[-1].strip():
        result.pop()
    return "\n".join(result) + "\n"


def find_version(text: str, version: str) -> tuple[str, list[str]]:
    """
    Returns a released version's date and the body under its heading.

    :param text: the whole changelog
    :param version: the version, such as 1.2.0
    :raises SystemExit: if the changelog has no such version
    """
    lines = strip_link_definitions(text.splitlines())
    for index, line in enumerate(lines):
        match = VERSION_HEADING.match(line)
        if match is not None and match["version"] == version:
            end = index + 1
            while end < len(lines) and not lines[end].startswith("## "):
                end += 1
            return match["date"], lines[index + 1 : end]
    sys.exit(f"{CHANGELOG} has no section for {version}. Run --release {version} first.")


def release_notes(text: str, version: str) -> str:
    """
    Returns the GitHub release notes for a version, laid out as in docs/templates/github/release-template.md.
    The entries come from the version's changelog section; the dependency updates and contributors come
    from the commits since the previous tag. Parts with nothing to say are left out.

    :param text: the whole changelog
    :param version: the version, such as 1.2.0
    """
    date, body = find_version(text, version)
    section = parse_section(body)

    tag = f"{TAG_PREFIX}{version}"
    end = tag if tag_exists(tag) else "HEAD"
    previous = latest_tag(f"{end}^") if tag_exists(tag) else latest_tag("HEAD")
    repo = github_url()

    def link(label: str, path: str) -> str:
        """Returns a link to a file as it was in this release, or just the label off GitHub."""
        return f"[{label}]({repo}/blob/{end}/{path})" if repo else label

    def entries(heading: str) -> list[list[str]]:
        """Returns a changelog heading's items, without their hidden markers."""
        items = list_items(section.lists.get(heading, []))
        return [[MARKER_PATTERN.sub("", item[0]), *item[1:]] for item in items]

    grouped: dict[str, list[list[str]]] = {name: [] for name in NOTES_SECTIONS}
    breaking: list[list[str]] = []
    for name, headings in NOTES_SECTIONS.items():
        for heading in headings:
            for item in entries(heading):
                if item[0].startswith(f"- {BREAKING_LABEL}"):
                    breaking.append([f"- {item[0].removeprefix(f'- {BREAKING_LABEL}')}", *item[1:]])
                else:
                    grouped[name].append(item)
    grouped["Breaking Changes"] = breaking + grouped["Breaking Changes"]

    dependencies = [
        [f"- {commit.sentence()}"]
        for commit in commits_between(previous, end)
        if commit.type == "build" and commit.scope in DEPENDENCY_SCOPES
    ]
    contributors = [[f"- {name}"] for name in contributors_between(previous, end)]

    lines = [f"# Release Notes - {version}", "", f"## Release Date: {date}"]
    for paragraph in section.summary:
        lines += [""] + paragraph

    def add(heading: str, items: list[list[str]], intro: str | None = None) -> None:
        """Adds a ### part with its items, if it has any."""
        if not items:
            return
        lines.extend(["", f"### {heading}", ""])
        if intro:
            lines.extend([intro, ""])
        lines.extend(line for item in items for line in item)

    for name in NOTES_SECTIONS:
        add(name, grouped[name])
    add("Dependencies", dependencies)
    add(
        "Contributors",
        contributors,
        "Thank you to the following contributors for their contributions to this release:",
    )

    lines += ["", "### Changelog", "", f"Please check the {link('CHANGELOG', CHANGELOG)} for a detailed list of changes."]

    documentation = entries("Documentation")
    lines += ["", "### Documentation", ""]
    if documentation:
        lines.extend(line for item in documentation for line in item)
        lines.append("")
    lines.append(f"For more detailed information, check the {link('README', 'README.md')}.")

    if repo:
        lines += ["", "### Support", "", f"If you encounter any issues or need assistance, please [create an issue]({repo}/issues)."]

    lines += [
        "",
        "### License",
        "",
        f"This project is licensed under the {LICENSE_NAME}. Please see the {link('LICENSE', 'LICENSE')} file for more details.",
    ]
    return "\n".join(lines) + "\n"


def main() -> None:
    """Parses the arguments, then updates the changelog or prints release notes."""
    parser = argparse.ArgumentParser(description=f"Update {CHANGELOG} from Conventional Commits.")
    action = parser.add_mutually_exclusive_group()
    action.add_argument("--release", metavar="VERSION", help="move [Unreleased] into this version")
    action.add_argument("--notes", metavar="VERSION", help="print this version's GitHub release notes")
    parser.add_argument("--dry-run", action="store_true", help="print the result instead of writing it")
    parser.add_argument("--quiet", action="store_true", help="say nothing when there's nothing to change")
    args = parser.parse_args()

    for version in (args.release, args.notes):
        if version is not None and not re.fullmatch(SEMVER, version):
            sys.exit(f"'{version}' isn't a semantic version such as 1.2.0.")

    path = repository_root() / CHANGELOG
    old = path.read_text(encoding="utf-8")

    if args.notes is not None:
        print(release_notes(old, args.notes), end="")
        return

    new = update(old, args.release, datetime.date.today())
    if args.dry_run:
        print(new, end="")
        return
    if new == old:
        if not args.quiet:
            print(f"{CHANGELOG} is already up to date.")
        return

    path.write_text(new, encoding="utf-8")
    if args.release is None:
        print(f"Updated [Unreleased] in {CHANGELOG}.")
    else:
        tag = f"{TAG_PREFIX}{args.release}"
        print(f"Released {args.release} in {CHANGELOG}. Commit it, then: git tag {tag} && git push origin {tag}")


if __name__ == "__main__":
    main()
