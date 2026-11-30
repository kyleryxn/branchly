"""Keeps CHANGELOG.md up to date from the Conventional Commit messages in Git, and writes GitHub release notes.

The modules, from the bottom up:

- config: the settings: which commit types go under which heading, the release notes' parts, and so on.
- git: running Git, and what it knows about tags, authors and the GitHub remote.
- commits: reading Conventional Commits out of git log.
- markdown: splitting a changelog into versions, headings, list items and summary paragraphs.
- unreleased: rebuilding the [Unreleased] section, and releasing it.
- notes: the GitHub release notes for a released version.

scripts/update_changelog.py is the command line that ties them together.
"""
