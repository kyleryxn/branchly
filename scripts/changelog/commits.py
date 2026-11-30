"""Reading Conventional Commits out of git log, and turning them into changelog entries."""

from __future__ import annotations

import re
from dataclasses import dataclass

from .config import BREAKING_LABEL, BREAKING_SECTION, CHANGELOG, SECTIONS
from .git import git, revision_range

COMMIT_PATTERN = re.compile(
    r"^(?P<type>[a-z]+)(?:\((?P<scope>[a-z0-9-]+)\))?(?P<bang>!)?: (?P<summary>.+)$"
)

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


def is_breaking(body: str) -> bool:
    """
    Tells whether a commit body has a breaking-change footer.

    :param body: the commit message after the subject line
    """
    return re.search(r"^BREAKING[ -]CHANGE: ", body, re.MULTILINE) is not None


def parse_commit(hash_: str, subject: str, body: str) -> Commit | None:
    """
    Reads one commit message, or returns None if its subject isn't a Conventional Commit.

    :param hash_: the commit's full hash
    :param subject: the message's first line
    :param body: the rest of the message
    """
    match = COMMIT_PATTERN.match(subject)
    if match is None:
        return None
    return Commit(
        hash=hash_,
        type=match["type"],
        scope=match["scope"],
        summary=match["summary"],
        breaking=match["bang"] is not None or is_breaking(body),
    )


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
        commit = parse_commit(hash_, subject, body)
        if commit is not None:
            commits.append(commit)
    return commits
