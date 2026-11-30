"""Running Git, and what it knows about tags, authors and the GitHub remote."""

from __future__ import annotations

import re
import subprocess
from pathlib import Path

from .config import TAG_PREFIX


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


def revision_range(start: str | None, end: str) -> str:
    """
    Returns the git log range for the commits after one revision, up to and including another.

    :param start: the last commit to leave out, such as the previous tag; None for the whole history
    :param end: the last commit to include
    """
    return f"{start}..{end}" if start else end


def contributors_between(start: str | None, end: str) -> list[str]:
    """
    Returns the names of everyone who wrote a commit in a range, alphabetically, leaving out bots.

    :param start: the last commit to leave out, such as the previous tag; None for the whole history
    :param end: the last commit to include
    """
    names = git("log", "--format=%aN", revision_range(start, end)).splitlines()
    return sorted({name for name in names if name and not name.endswith("[bot]")}, key=str.casefold)
