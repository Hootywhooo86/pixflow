# Working on Pixflow

Pixflow is Flow plus a thin pixel layer. Keep the layer thin and Flow's updates merge by themselves.

## The pixel layer

- New code lives in its own files under `app/src/main/java/io/github/aedev/flow/ui/pixel/`. Edits to Flow's files stay tiny, and nothing of Flow's is moved or renamed.
- `scripts/pixel/pixelize.py` swaps library imports for the pixel drop-ins listed in `scripts/pixel/imports.txt`, in every screen. Run it after adding a screen or a line to `imports.txt`. The build fails its `--check` otherwise.
- New texts go in `app/src/main/res/values/pixflow_strings.xml`.

## Build locally

JDK 21 and the Android SDK platform 37.1:

```sh
./gradlew :app:assembleGithubDebug
./gradlew :app:testGithubDebugUnitTest
```

A release build is unsigned unless `release.keystore` is in the project root and `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` are set. For the public test key: `cp .github/pixflow-test.keystore release.keystore`, with `android`, `pixflow` and `android`.

## How Flow's releases come in

`.github/workflows/sync-flow.yml` runs `scripts/pixel/sync-flow.sh` every day. The script merges the newest stable release and settles by itself:

- `.github/` and `README.md`: always Pixflow's.
- Files Pixflow deleted: stay deleted.
- Conflicts caused by the import swap: it pixelizes both sides, merges the imports as a set, and merges the rest as usual.

Everything else that conflicts waits for a person. The merge lands as one ordinary commit whose `Flow-Commit:` line records what came in. Keep that line if you rewrite the commit: the next sync reads it.

GitHub stops scheduled workflows in a public repository after 60 days without activity. If that happens, turn Sync Flow back on in the Actions tab.

## When a sync needs help

The `flow-sync` issue names the files or the failed step. In a clone with the full history, on an up-to-date `main`:

```sh
scripts/pixel/sync-flow.sh             # merges, then lists the files that need you
# fix each file, then: git add <file>
scripts/pixel/sync-flow.sh --continue  # pixelizes and commits, on branch sync/flow-<tag>
./gradlew :app:testGithubDebugUnitTest
git push origin HEAD:main
```

If the issue says the build or tests failed, the merge itself was clean: run the first command, fix the code in a second commit, then test and push the same way.

Don't push your work to the `sync/flow-<tag>` branch; the daily run overwrites it.

To rehearse a merge with any Flow commit: `scripts/pixel/sync-flow.sh --ref <commit>` in a throwaway clone.
