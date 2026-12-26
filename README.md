# RoundMate

RoundMate is a digital scorecard for card games, board games, and other games played over multiple rounds. Create a game, select the players, and enter their scores after each round. RoundMate keeps a running total and shows the standings.

- Reuse saved players and game setups. Choose whether the highest or lowest total wins.
- Enter positive or negative scores, correct earlier rounds, and reorder players on the scorecard.
- Resume a game from your history or reopen a finished game.
- Use the app in English or German, or follow the device language.

Android saves your players, games, and settings on the device. The iOS target runs the shared scorecard with in-memory storage, so its data resets when the app restarts.

## Build and run

RoundMate uses Kotlin Multiplatform and Compose Multiplatform. The project includes Kotlin Toolchain wrappers that download the pinned version on first use. Open the project in Android Studio or run these commands from the repository root on macOS or Linux:

```sh
./kotlin run -m androidApp
./kotlin test -m shared
```

On Windows, use `.\kotlin.bat` in place of `./kotlin`. To run the iOS target, use `./kotlin run -m iosApp` on macOS with Xcode installed.

- [androidApp](./androidApp) contains the Android entry point and resources.
- [iosApp](./iosApp) contains the iOS host app.
- [shared](./shared) contains the Compose UI, scoring logic, platform-specific code, and tests.

## License

RoundMate was built with AI-assisted coding. The project’s original work is dedicated to the public domain under [CC0 1.0 Universal](./LICENSE). Third-party materials retain their own licenses, including the Apache 2.0 license on the bundled Kotlin Toolchain wrappers.
