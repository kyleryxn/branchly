"""The settings: what goes where in the changelog and the release notes. Change these, not the code."""

# The changelog headings commits go under, and the commit types listed under each. Types not listed
# here are left out, since users don't notice them.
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

# A semantic version, such as 1.2.0 or 1.2.0-rc.1.
SEMVER = r"\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?"
