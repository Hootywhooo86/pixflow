# Contributing to Pixflow

Found a bug or have an idea? Open an [issue](https://github.com/Hootywhooo86/pixflow/issues) and say which build you have (Settings, About) and which phone.

For code, read [PIXFLOW.md](PIXFLOW.md) first: it explains how the pixel layer works and how to build. Before you open a pull request:

```sh
./gradlew spotlessKotlinApply
python3 scripts/pixel/pixelize.py
./gradlew :app:testGithubDebugUnitTest
```

New texts go in `app/src/main/res/values/pixflow_strings.xml`. Contributions are under the [GPL-3.0](License), like the rest of the app.
