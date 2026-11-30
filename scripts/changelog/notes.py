"""The GitHub release notes for a released version, laid out as in docs/templates/github/release-template.md.

The entries come from the version's changelog section; the dependency updates and contributors come
from the commits since the previous tag. Parts with nothing to say are left out.
"""

from __future__ import annotations

from dataclasses import dataclass

from .commits import commits_between
from .config import (
    BREAKING_LABEL,
    CHANGELOG,
    DEPENDENCY_SCOPES,
    LICENSE_NAME,
    NOTES_SECTIONS,
    TAG_PREFIX,
)
from .git import contributors_between, github_url, latest_tag, tag_exists
from .markdown import Section, find_version, list_items, parse_section, strip_marker

CONTRIBUTORS_INTRO = "Thank you to the following contributors for their contributions to this release:"


@dataclass(frozen=True)
class Links:
    """Links to the repository's files as they were in the release."""

    repo: str | None
    """The repository's GitHub page, or None if it isn't on GitHub."""

    ref: str
    """The tag, or HEAD for a release that isn't tagged yet."""

    def file(self, label: str, path: str) -> str:
        """
        Returns a link to a file at the release, or just the label off GitHub.

        :param label: the link's text
        :param path: the file, from the top of the repository
        """
        return f"[{label}]({self.repo}/blob/{self.ref}/{path})" if self.repo else label


def entries(section: Section, heading: str) -> list[list[str]]:
    """
    Returns the items under one of the changelog's headings, without their hidden comments.

    :param section: the version's body
    :param heading: the ### heading, such as Added
    """
    items = list_items(section.lists.get(heading, []))
    return [[strip_marker(item[0]), *item[1:]] for item in items]


def grouped_entries(section: Section) -> dict[str, list[list[str]]]:
    """
    Returns the changelog's items under the release notes' headings. Breaking ones go under Breaking
    Changes, first, without their label.

    :param section: the version's body
    """
    grouped: dict[str, list[list[str]]] = {name: [] for name in NOTES_SECTIONS}
    breaking: list[list[str]] = []
    for name, headings in NOTES_SECTIONS.items():
        for heading in headings:
            for item in entries(section, heading):
                if item[0].startswith(f"- {BREAKING_LABEL}"):
                    breaking.append([f"- {item[0].removeprefix(f'- {BREAKING_LABEL}')}", *item[1:]])
                else:
                    grouped[name].append(item)
    grouped["Breaking Changes"] = breaking + grouped["Breaking Changes"]
    return grouped


def part(heading: str, items: list[list[str]], intro: str | None = None) -> list[str]:
    """
    Returns a ### part listing items, or nothing if there are none.

    :param heading: the part's heading
    :param items: the list items, each with its continuation lines
    :param intro: a sentence to put before the list, if any
    """
    if not items:
        return []
    lines = ["", f"### {heading}", ""]
    if intro:
        lines += [intro, ""]
    return lines + [line for item in items for line in item]


def release_notes(text: str, version: str) -> str:
    """
    Returns the GitHub release notes for a version.

    :param text: the whole changelog
    :param version: the version, such as 1.2.0
    :raises ChangelogError: if the changelog has no section for the version
    """
    date, body = find_version(text, version)
    section = parse_section(body)

    tag = f"{TAG_PREFIX}{version}"
    tagged = tag_exists(tag)
    end = tag if tagged else "HEAD"
    previous = latest_tag(f"{end}^") if tagged else latest_tag("HEAD")
    links = Links(github_url(), end)

    lines = [f"# Release Notes - {version}", "", f"## Release Date: {date}"]
    for paragraph in section.summary:
        lines += [""] + paragraph

    for name, items in grouped_entries(section).items():
        lines += part(name, items)

    dependencies = [
        [f"- {commit.sentence()}"]
        for commit in commits_between(previous, end)
        if commit.type == "build" and commit.scope in DEPENDENCY_SCOPES
    ]
    lines += part("Dependencies", dependencies)
    contributors = [[f"- {name}"] for name in contributors_between(previous, end)]
    lines += part("Contributors", contributors, CONTRIBUTORS_INTRO)

    changelog = links.file("CHANGELOG", CHANGELOG)
    lines += ["", "### Changelog", "", f"Please check the {changelog} for a detailed list of changes."]

    lines += ["", "### Documentation", ""]
    documentation = entries(section, "Documentation")
    if documentation:
        lines += [line for item in documentation for line in item] + [""]
    lines.append(f"For more detailed information, check the {links.file('README', 'README.md')}.")

    if links.repo:
        issues = f"[create an issue]({links.repo}/issues)"
        lines += ["", "### Support", "", f"If you encounter any issues or need assistance, please {issues}."]

    license_link = links.file("LICENSE", "LICENSE")
    lines += [
        "",
        "### License",
        "",
        f"This project is licensed under the {LICENSE_NAME}. Please see the {license_link} file for more details.",
    ]
    return "\n".join(lines) + "\n"
