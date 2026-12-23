# NordChat

Add private messages, ignore lists, chat filters and automatic mutes to Paper and Folia.

## Install

1. Download [NordChat-2.0.3.jar](https://github.com/NetGraniz/NordChat/releases/download/v2.0.3/NordChat-2.0.3.jar).
2. Stop your Paper or Folia server. Put the JAR in its `plugins` folder. Remove any older NordChat JAR.
3. Start it to create the settings files.

Supports Minecraft 26.3. Built with Java 25.

## Settings to check first

Open `plugins/NordChat` and run `/nordchat reload` after editing.

- **Chat language** — In `filter.yml`, set `language.enforce-latin-script` to `false` to allow Cyrillic and other scripts.
- **Automatic mutes** — By default, a third identical message in 30 seconds triggers a mute. Repeated violations increase the mute from 30 seconds to 5 minutes, 1 hour and then 1 day. Edit `punishments.mute-durations-seconds` in `filter.yml` and blocked words in `banwords.yml`.
- **Ignore lists** — In `config.yml`, `temporary-ignore-days` defaults to 7. Setting it to 0 keeps ignores until manually removed.
- **Messages** — Edit `deaths.yml` for death messages and `tab.yml` for the player list.

## Player commands and permissions

Everyone has these by default.

| Command | What it does | Permission |
| --- | --- | --- |
| `/msg <player> <message>` | Send a private message. Also works with `/w`, `/pm` or `/whisper`. | `nordchat.msg` |
| `/reply <message>` | Reply to the last person who messaged you. Shortcut: `/r`. | `nordchat.reply` |
| `/last <message>` | Message the last person you wrote to. | `nordchat.last` |
| `/ignore <player>` | Toggle a temporary ignore. | `nordchat.ignore` |
| `/ignorehard <player>` | Ignore someone until you undo it. | `nordchat.ignorehard` |
| `/ignorelist` | Show both lists. | `nordchat.ignorelist` |
| `/ignoredeathmsgs <player>` | Toggle one player's death messages. | `nordchat.ignoredeathmsgs` |
| `/togglechat` | Hide or show global chat. | `nordchat.togglechat` |
| `/toggleprivatemsgs` | Turn incoming private messages on or off. | `nordchat.toggleprivatemsgs` |
| `/toggledeathmsgs` | Toggle death messages until disconnecting. | `nordchat.toggledeathmsgs` |
| `/toggledeathmsgshard` | Keep the setting across logins. | `nordchat.toggledeathmsgshard` |
| `/kill` | Kill your own character. | `nordchat.kill` |

## Staff permissions

Operators have both by default.

- `nordchat.admin` allows `/nordchat reload` and all moderation actions, including `health`, `reload`, and `status`.
- `nordchat.unmute` allows `/unmute <player>` to lift an active mute and preserve the violation count.
- `nordchat.reset` allows `/reset <player>` to lift an active mute and clear the violation count.
- `nordchat.status` allows `/status <player>` to view the active mute and violation count.

The three actions also remain available under `/nordchat moderation`.
- `nordchat.moderation.bypass` skips language, spam, blocked word and mute checks. Use a regular account to check your filters.

## License

Versions from 2.0.2 and current development on `main` are licensed under [GNU GPL v3.0 only](LICENSE). Version 2.0.1 remains available under the MIT License stated on its release page.
