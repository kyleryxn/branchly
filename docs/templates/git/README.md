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
| Code in two modules | `fix/42-blank-names` | `fix: `, plus `Refs #42` as a footer |
| Code | `main` | blank: there's nothing to go on |

The type comes from the files when they're all one kind, otherwise from a branch named
`<type>/...`; the scope is added when every file is in the same module. A number at the start of
the branch name (`fix/42-...` or `42-...`) becomes a `Refs #42` footer. Messages that already have
text are left alone: `-m`, `-F`, `--amend`, merges and squashes. IntelliJ's commit window passes
its message with `-F`, so it isn't pre-filled there; the check still runs.

A short commit can skip the editor; the hook still checks it:

```sh
git commit -m "fix(api): reject unknown places"
```

## The changelog

After every commit, pull, merge, rebase and amend, a hook runs `scripts/update_changelog.py`, which
rebuilds the `[Unreleased]` section of `CHANGELOG.md` from the commits since the last `v*` tag:

| Commit type | Changelog heading |
|---|---|
| `feat` | Added |
| `perf`, `revert` | Changed |
| `fix` | Fixed |
| anything marked breaking (`feat!:` or a `BREAKING CHANGE:` footer) | its own heading, or Changed |

Other types are left out, since users don't notice them. The hook only changes the file in your
working tree, so the update goes in with the next commit you stage it in; the hook can't add it to
the commit that triggered it, because that commit's hash is in the entry.

The commit entries, the lines ending in a linked hash, are rebuilt each time, so to reword one,
reword the commit. Anything else you write in `[Unreleased]` is kept under its heading, above the
commit entries, and moves into the release with them; that's the place for notes no commit covers,
such as a `### Security` or `### Deprecated` line. Released sections are never touched.

If a rebase or merge stops on a conflict in `CHANGELOG.md`, it doesn't matter which side you keep:
`git checkout --ours CHANGELOG.md`, `git add` it and continue, and the hook rebuilds the section
once the rebase or merge is done.

To release, run `scripts/update_changelog.py --release 1.2.0`, commit the result, then tag that
commit `v1.2.0`. The next run starts from the tag.
