# Templates

The conventions this repository follows, and what puts each one to use.

| Template | Used by |
|---|---|
| [Commit messages](git/commits/README.md) | `./gradlew setupGit`: `git commit` and the `git feat`-style aliases open them, and the `.githooks` fill in and check the subject. |
| [Branch names](github/branch-temlates.md) | The `prepare-commit-msg` hook, which takes the commit type and issue number from the branch name. |
| [Changelog entries](changelog-entry-template.md) | `scripts/update_changelog.py`, which the Git hooks run to keep `CHANGELOG.md`'s `[Unreleased]` section up to date. |
| [Release notes](github/release-template.md) | The release workflow, which publishes a GitHub release from `CHANGELOG.md` when a `v*` tag is pushed. |
| [Pull requests](../../.github/pull_request_template.md) | GitHub, which starts every new pull request from it. It lives in `.github/` because that's the only place GitHub reads it from. |
| [Bug reports](../../.github/ISSUE_TEMPLATE/bug_report.md) | GitHub's "New issue" page, likewise from `.github/`. |
| [To-do entries](todo-entry-template.md) | `TODO.md`, by hand. |
