# Commit message templates

Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/):
`<type>(<scope>): <summary>`, for example `feat(frontend): show sex icons in the people list`.

| File | Starts the message with |
|---|---|
| `commit.txt` | Nothing; lists every type. Good as the default. |
| `feat.txt` | `feat:` a new feature for the user |
| `fix.txt` | `fix:` a bug fix |
| `docs.txt` | `docs:` documentation only |
| `style.txt` | `style:` formatting only, no change in behavior |
| `refactor.txt` | `refactor:` restructuring without changing behavior |
| `perf.txt` | `perf:` faster or lighter |
| `test.txt` | `test:` tests only |
| `build.txt` | `build:` Gradle, build-logic, npm, Docker |
| `ci.txt` | `ci:` GitHub workflows, Dependabot |
| `chore.txt` | `chore:` upkeep that fits nowhere else |

Scopes are the module names (`domain`, `application`, `api`, `persistence`, `geonames`, `app`,
`test-support`, `frontend`, `build-logic`), plus `deps` for dependency updates.

## Setting up

Run once per clone:

```sh
./gradlew setupGit
```

It changes only this clone's `.git/config`:

- `git commit` opens `commit.txt`.
- `git feat`, `git fix`, `git docs` and so on open that type's template, with the prefix already
  typed. They take the usual `git commit` options, as in `git fix -a`.
- The `prepare-commit-msg` hook in `.githooks/` fills in the type and scope before the editor opens
  (see below).
- The `commit-msg` hook in `.githooks/` rejects a subject that isn't `<type>(<scope>): <summary>`,
  has an empty summary, ends with a period, or runs past 72 characters. Merge, revert and fixup
  messages that Git writes are let through. Skip the check for one commit with
  `git commit --no-verify`.
- The `post-commit`, `post-merge` and `post-rewrite` hooks rebuild the `[Unreleased]` section of
  `CHANGELOG.md` (see [The changelog](#the-changelog)).

Adding a template here adds its alias the next time you run `setupGit`, and the hook picks up the
new type straight away.

## Committing

`git feat` opens your editor on `feat: `. Type the summary after it, add a body under the question
if the change needs explaining, then save and close. Lines starting with `#` are dropped from the
message. If you close the editor without changing anything, Git cancels the commit.

### What gets filled in

Before the editor opens, `prepare-commit-msg` guesses what it can, so usually only the summary is
left to type:

| Staged | Branch | First line |
|---|---|---|
| Only `branchly-domain/src/test/...` | any | `test(domain): ` |
| Only `.spec.ts` files in `frontend/` | any | `test(frontend): ` |
| Only `docs/` or `.md` files | any | `docs: ` |
| Only `.github/` | any | `ci: ` |
| Only `libs.versions.toml` or `package*.json` | any | `build(deps): ` |
| Only Gradle files or `build-logic/` | any | `build: ` (`build(build-logic): ` if all in there) |
| Code in one module, with `git feat` | any | `feat(api): ` |
| Code in two modules | `bugfix/42` | `fix: `, plus `Refs #42` as a footer |
| Code | `main` | blank: there's nothing to go on |

The type comes from the files when they're all one kind, otherwise from the branch prefix in
[the branch names](../../github/branch-temlates.md):

| Branch | Type |
|---|---|
| `feature/` | `feat` |
| `bugfix/`, `hotfix/` | `fix` |
| `documentation/` | `docs` |
| `ci-cd/` | `ci` |
| `refactor/`, `style/`, `chore/` | the same |
| `release/`, `experiment/` | none: they hold all kinds of commits |

The scope is added when every file is in the same module. A number right after the prefix
(`bugfix/42` or `feature/42-person-timeline`) becomes a `Refs #42` footer. Messages that already have
text are left alone: `-m`, `-F`, `--amend`, merges and squashes. IntelliJ's commit window passes
its message with `-F`, so it isn't pre-filled there; the check still runs.

A short commit can skip the editor; the hook still checks it:

```sh
git commit -m "fix(api): reject unknown places"
```

## The changelog

After every commit, pull, merge, rebase and amend, a hook runs `scripts/update_changelog.py`, which
rebuilds the `[Unreleased]` section of `CHANGELOG.md` from the commits since the last `v*` tag. Each
version follows [the changelog template](../../changelog-entry-template.md):

| Commit type | Changelog heading |
|---|---|
| `feat` | Added |
| `revert` | Changed |
| `fix` | Fixed |
| `docs` | Documentation |
| `perf` | Miscellaneous |
| anything marked breaking (`feat!:` or a `BREAKING CHANGE:` footer) | its own heading, or Changed |

Other types are left out, since users don't notice them, and so are commits that only change
`CHANGELOG.md`. This mapping, the release notes' headings and the other settings are in
`scripts/changelog/config.py`. The hook only changes the file in your working tree, so the update
goes in with the next commit you stage it in.

Each commit entry ends in a hidden `<!-- 9fcb841 -->` comment with its commit's hash. It doesn't
show when the Markdown is rendered; it's how the script knows the line is its own. Those lines are
rebuilt each time, so to reword one, reword the commit. `--release` removes the comments from the
version it creates, since released sections are never rebuilt. If you delete a comment by hand, the
line is still recognized as long as its text matches the commit's, and the comment comes back on the
next run; edit the text too and it counts as your own line, next to a fresh entry for the commit.

Everything else you write in `[Unreleased]` is kept and moves into the release with it:

- Bullets stay under their heading, above the commit entries. That's the place for notes no commit
  covers, such as a `### Security`, `### Deprecated` or `### Removed` line.
- Paragraphs that aren't a list become the version's summary, at the end of the section, as in the
  template.

Released sections are never touched.

If a rebase or merge stops on a conflict in `CHANGELOG.md`, it doesn't matter which side you keep:
`git checkout --ours CHANGELOG.md`, `git add` it and continue, and the hook rebuilds the section
once the rebase or merge is done.

## Releasing

1. Run `scripts/update_changelog.py --release 1.2.0`. It moves `[Unreleased]` into
   `## **[1.2.0] - <today>**`.
2. Optionally, preview the GitHub release notes with `scripts/update_changelog.py --notes 1.2.0`.
3. Commit the change, then tag and push it: `git tag v1.2.0 && git push origin v1.2.0`.

Pushing the tag runs the release workflow (`.github/workflows/release.yml`), which publishes a GitHub
release with those notes, laid out as in [the release template](../../github/release-template.md):

| Release notes | From |
|---|---|
| New Features | Added |
| Enhancements | Changed, Miscellaneous |
| Bug Fixes | Fixed, Security |
| Breaking Changes | entries marked **Breaking:**, Deprecated, Removed |
| Dependencies | `build(deps)` and `build(deps-dev)` commits since the previous tag |
| Contributors | the commits' authors since the previous tag, without bots |
| Documentation | Documentation, plus a link to the README |

The summary paragraph goes under the release date. Parts with nothing in them are left out, and so
is the template's Installation part, since there's nothing to install yet. The next changelog run
starts from the new tag.
