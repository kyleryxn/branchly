#!/usr/bin/env python3
"""Updates CHANGELOG.md from the Conventional Commit messages in Git.

The commit entries in [Unreleased] are rebuilt from every commit since the last release tag, so they
always match the history, survive rebases and squashes, and running the script twice changes nothing.
Lines you write there yourself are kept under their heading, above the commit entries; a line counts as
generated only if it ends in a commit hash, such as ([9fcb841](...)). Released sections are never
touched.

Which commits make it in, and under which Keep a Changelog heading, is set by SECTIONS below. Commits
that don't follow <type>(<scope>): <summary>, merges, and types that users don't notice (docs, test,
build, ci, ...) are left out, unless the commit is marked breaking with ! or a BREAKING CHANGE footer.

The post-commit, post-merge and post-rewrite hooks in .githooks run it with --quiet, so [Unreleased] is
rebuilt after every commit, pull and rebase. Run it by hand to release:

    scripts/update_changelog.py                   rebuild [Unreleased]
    scripts/update_changelog.py --dry-run         print the new changelog instead of writing it
    scripts/update_changelog.py --quiet           rebuild, saying nothing if it's already up to date
    scripts/update_changelog.py --release 1.2.0   move [Unreleased] into [1.2.0] - <today>

After --release, tag the commit that contains the change: git tag v1.2.0.
"""

from __future__ import annotations

import argparse
import datetime
import re
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

# Keep a Changelog headings, in the order they appear, and the commit types listed under each.
SECTIONS: dict[str, tuple[str, ...]] = {
    "Added": ("feat",),
    "Changed": ("perf", "revert"),
    "Fixed": ("fix",),
}

# Where a breaking commit goes when its type has no section of its own, such as refactor!.
BREAKING_SECTION = "Changed"

# Every Keep a Changelog heading, in its order; hand-written ones such as Security go here too.
HEADING_ORDER = ("Added", "Changed", "Deprecated", "Removed", "Fixed", "Security")

TAG_PREFIX = "v"

COMMIT_PATTERN = re.compile(
    r"^(?P<type>[a-z]+)(?:\((?P<scope>[a-z0-9-]+)\))?(?P<bang>!)?: (?P<summary>.+)$"
)
LINK_PATTERN = re.compile(r"^\[(?P<name>[^\]]+)\]: (?P<url>\S+)\s*$")
# An entry this script wrote: a bullet ending in the commit's short hash, linked or not.
GENERATED_PATTERN = re.compile(r"^- .* \((?:\[[0-9a-f]{7}\]\(\S+/commit/[0-9a-f]{40}\)|[0-9a-f]{7})\)$")
UNRELEASED_HEADING = "## [Unreleased]"

# git log fields are split by the unit separator and records by the record separator, since neither
# can appear in a commit message.
FIELD_SEPARATOR = "\x1f"
RECORD_SEPARATOR = "\x1e"


@dataclass(frozen=True)
class Commit:
    """One Conventional Commit, reduced to what the changelog shows."""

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

    def entry(self, repo_url: str | None) -> str:
        """
        Returns the commit as a changelog bullet.

        :param repo_url: the GitHub page of the repository, to link the commit; None for no link
        """
        summary = self.summary[0].upper() + self.summary[1:]
        parts = ["-"]
        if self.breaking:
            parts.append("**Breaking:**")
        if self.scope:
            parts.append(f"**{self.scope}:**")
        parts.append(summary)
        short = self.hash[:7]
        if repo_url:
            parts.append(f"([{short}]({repo_url}/commit/{self.hash}))")
        else:
            parts.append(f"({short})")
        return " ".join(parts)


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


def last_release_tag() -> str | None:
    """Returns the newest release tag reachable from HEAD, or None if nothing has been released."""
    try:
        return git("describe", "--tags", "--abbrev=0", f"--match={TAG_PREFIX}[0-9]*").strip()
    except subprocess.CalledProcessError:
        return None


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


def commits_since(tag: str | None) -> list[Commit]:
    """
    Returns the Conventional Commits after a tag, newest first, skipping merges and other messages.

    :param tag: the last release tag, or None for the whole history
    """
    revisions = f"{tag}..HEAD" if tag else "HEAD"
    log = git(
        "log",
        "--no-merges",
        f"--format=%H{FIELD_SEPARATOR}%s{FIELD_SEPARATOR}%b{RECORD_SEPARATOR}",
        revisions,
    )
    commits = []
    for record in log.split(RECORD_SEPARATOR):
        record = record.strip("\n")
        if not record:
            continue
        hash_, subject, body = record.split(FIELD_SEPARATOR)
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


def tidy(lines: list[str]) -> list[str]:
    """
    Returns the lines without blank lines at either end, and with each run of blank lines cut to one.

    :param lines: the lines to tidy
    """
    tidied: list[str] = []
    for line in lines:
        if line.strip() or (tidied and tidied[-1].strip()):
            tidied.append(line)
    while tidied and not tidied[-1].strip():
        tidied.pop()
    return tidied


def manual_lines(body: list[str]) -> dict[str | None, list[str]]:
    """
    Returns the hand-written lines of a section, by the ### heading they're under.

    :param body: the lines of the section after its ## heading
    :return: the lines under each heading, in order; the key None holds any lines before the first heading
    """
    manual: dict[str | None, list[str]] = {}
    heading: str | None = None
    for line in body:
        if line.startswith("### "):
            heading = line.removeprefix("### ").strip()
            manual.setdefault(heading, [])
        elif not GENERATED_PATTERN.match(line):
            manual.setdefault(heading, []).append(line)
    return {heading: tidy(lines) for heading, lines in manual.items() if tidy(lines)}


def render_entries(
    commits: list[Commit], repo_url: str | None, manual: dict[str | None, list[str]]
) -> list[str]:
    """
    Returns the body of a section: any text before the first heading, then one ### heading per kind of
    change that has entries, with the hand-written lines first and the commits, breaking ones first, after.

    :param commits: the commits in the section, newest first
    :param repo_url: the GitHub page of the repository, or None
    :param manual: the hand-written lines to keep, by heading, as manual_lines returns them
    """
    lines: list[str] = []
    if None in manual:
        lines.append("")
        lines.extend(manual[None])

    extra_headings = [heading for heading in manual if heading is not None and heading not in HEADING_ORDER]
    for heading in [*HEADING_ORDER, *extra_headings]:
        chosen = [commit for commit in commits if commit.section() == heading]
        notes = manual.get(heading, [])
        if not chosen and not notes:
            continue
        chosen.sort(key=lambda commit: not commit.breaking)
        lines.append("")
        lines.append(f"### {heading}")
        lines.append("")
        lines.extend(notes)
        lines.extend(commit.entry(repo_url) for commit in chosen)
    return lines


def split_changelog(text: str) -> tuple[list[str], list[str], list[str], dict[str, str]]:
    """
    Splits the changelog into the part before [Unreleased], its body, the released sections after it,
    and the link definitions at the bottom.

    :param text: the whole changelog
    :raises SystemExit: if there's no [Unreleased] heading
    """
    lines = text.splitlines()

    links: dict[str, str] = {}
    while lines and (LINK_PATTERN.match(lines[-1]) or not lines[-1].strip()):
        match = LINK_PATTERN.match(lines.pop())
        if match is not None:
            links[match["name"]] = match["url"]
    links = dict(reversed(links.items()))

    try:
        start = lines.index(UNRELEASED_HEADING)
    except ValueError:
        sys.exit(f"CHANGELOG.md has no '{UNRELEASED_HEADING}' heading to update.")

    end = start + 1
    while end < len(lines) and not lines[end].startswith("## "):
        end += 1

    return lines[: start + 1], lines[start + 1 : end], lines[end:], links


def render_links(links: dict[str, str], release: str | None) -> list[str]:
    """
    Returns the link definitions for the bottom of the changelog: [Unreleased], then the new release
    if there is one, then the older versions in the order they were.

    :param links: the version names and their URLs
    :param release: the version being released, or None
    """
    first = [name for name in ("Unreleased", release) if name in links]
    names = first + [name for name in links if name not in first]
    return [f"[{name}]: {links[name]}" for name in names]


def update(text: str, release: str | None, today: datetime.date) -> str:
    """
    Returns the changelog with [Unreleased]'s commit entries rebuilt from Git, keeping its hand-written
    lines, and optionally released.

    :param text: the current changelog
    :param release: the version to release, such as 1.2.0, or None to only rebuild [Unreleased]
    :param today: the date to give a release
    """
    head, unreleased, released, links = split_changelog(text)
    tag = last_release_tag()
    repo_url = github_url()
    entries = render_entries(commits_since(tag), repo_url, manual_lines(unreleased))

    body: list[str] = []
    if release is None:
        body = entries
    else:
        if not entries:
            sys.exit("There's nothing in [Unreleased] to release.")
        body.append("")
        body.append(f"## [{release}] - {today.isoformat()}")
        body.extend(entries)

    if repo_url:
        new_tag = f"{TAG_PREFIX}{release}" if release else None
        if new_tag:
            since = tag if tag else first_commit()
            links[release] = f"{repo_url}/compare/{since}...{new_tag}"
        latest = new_tag or tag
        if latest:
            links["Unreleased"] = f"{repo_url}/compare/{latest}...HEAD"
        else:
            links["Unreleased"] = f"{repo_url}/commits/HEAD"

    result = head + body
    if released:
        result += [""] + released
    while result and not result[-1].strip():
        result.pop()
    if links:
        result += [""] + render_links(links, release)
    return "\n".join(result) + "\n"


def first_commit() -> str:
    """Returns the hash of the repository's first commit, the start of the first release."""
    return git("rev-list", "--max-parents=0", "HEAD").split()[0]


def main() -> None:
    """Parses the arguments and updates or prints the changelog."""
    parser = argparse.ArgumentParser(description="Update CHANGELOG.md from Conventional Commits.")
    parser.add_argument("--release", metavar="VERSION", help="move [Unreleased] into this version")
    parser.add_argument("--dry-run", action="store_true", help="print the result instead of writing it")
    parser.add_argument("--quiet", action="store_true", help="say nothing when there's nothing to change")
    args = parser.parse_args()

    if args.release is not None and not re.fullmatch(r"\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?", args.release):
        sys.exit(f"'{args.release}' isn't a semantic version such as 1.2.0.")

    path = repository_root() / "CHANGELOG.md"
    old = path.read_text(encoding="utf-8")
    new = update(old, args.release, datetime.date.today())

    if args.dry_run:
        print(new, end="")
        return
    if new == old:
        if not args.quiet:
            print("CHANGELOG.md is already up to date.")
        return

    path.write_text(new, encoding="utf-8")
    if args.release is None:
        print("Updated [Unreleased] in CHANGELOG.md.")
    else:
        print(f"Released {args.release} in CHANGELOG.md. Commit it, then tag it: git tag {TAG_PREFIX}{args.release}")


if __name__ == "__main__":
    main()
