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
list become the summary at the end. Released sections are never touched.

Which commits make it in, and under which heading, is set in changelog/config.py. Merges, commits that
only change CHANGELOG.md, commits that don't follow <type>(<scope>): <summary>, and types that users
don't notice (refactor, style, test, build, ci, chore) are left out, unless the commit is marked
breaking with ! or a BREAKING CHANGE footer.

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

The work is done by the changelog package next to this file; this is only its command line.
"""

from __future__ import annotations

import argparse
import datetime
import re
import sys

from changelog.config import CHANGELOG, SEMVER, TAG_PREFIX
from changelog.git import repository_root
from changelog.markdown import ChangelogError
from changelog.notes import release_notes
from changelog.unreleased import update


def parse_arguments() -> argparse.Namespace:
    """
    Reads the command line.

    :raises SystemExit: if the arguments are wrong, or a version isn't a semantic version
    """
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
    return args


def run(args: argparse.Namespace) -> None:
    """
    Updates the changelog, or prints release notes, as the arguments ask.

    :param args: the parsed command line
    :raises ChangelogError: if the changelog can't be updated or read as asked
    """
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


def main() -> None:
    """Runs the command line, turning a changelog problem into an error message and exit code 1."""
    try:
        run(parse_arguments())
    except ChangelogError as error:
        sys.exit(str(error))


if __name__ == "__main__":
    main()
