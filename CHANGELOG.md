# Changes

## 2.0.3

- Added standalone `/unmute`, `/reset`, and `/status` commands with separate moderation permissions while retaining their existing nested forms.

## 2.0.2

- Added independent `nordchat.unmute` and `nordchat.reset` permissions for moderation. Administrators retain access to all actions.

## 2.0.1

- Removed unused internal methods and imports without changing chat, moderation, persistence, or tab behavior.

## 2.0.0

- Use only the current NordChat configuration and SQLite databases.
- Consolidate administration under `/nordchat`.
- Remove obsolete import and compatibility code.
