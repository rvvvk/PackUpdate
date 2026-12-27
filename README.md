# PackUpdate

A Paper plugin that asks players before reloading an updated resource pack, so nobody gets interrupted mid-game.

## Features

- Checks your pack link for changes every 5 minutes (configurable), off the main thread
- Shows online players clickable **[Update now]** and **[Later]** buttons
- Updates only the players who accept; everyone else gets the new pack on their next join

## Requirements

- Paper 26.3 (built against build 167)

## Installation

1. Download `PackUpdate-1.0.0.jar` from the [latest release](https://github.com/rvvvk/PackUpdate/releases/latest).
2. Copy it into your server's `plugins/` folder.
3. Start the server once, then edit `plugins/PackUpdate/config.yml`.
4. Restart the server.

Leave `resource-pack` in `server.properties` empty, otherwise players get the pack without being asked.

## Building from source

You need JDK 25 and Gradle 9.1+. Run `gradle build`; the jar is written to `build/libs/`.

## Configuration

```yaml
# Direct download link to your resource pack .zip
pack-url: "https://example.com/pack.zip"
# How often to check whether the file changed (minimum 30)
check-interval-seconds: 300
```

## Commands

| Command | Description | Permission |
|---|---|---|
| `/packupdate accept` | Load the latest pack | Everyone |
| `/packupdate later` | Wait until your next join | Everyone |
| `/packupdate check` | Check for a new pack now | `packupdate.admin` (ops) |

## License

[MIT](LICENSE) © 2026 rvvvk
