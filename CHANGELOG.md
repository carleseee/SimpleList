# Changelog

## 1.1.0

### Lists and To-Do
- FAB now adds an item or task directly and focuses the input with the keyboard ready.
- List and to-do actions moved into the header pencil menu: new list, edit active list, manage lists (and equivalents for To-Do).
- Removed the duplicate "Select" button from the Lists and To-Do headers.

### Quick-add sheets
- Quick-add panels are rendered inside the activity window: no separate dialog, no slide animation, no keyboard layout jump or status-bar clipping.
- Fixed the header inset and kept the panel scrollable between the status bar and the keyboard.

### Sync and keys
- Available object keys are propagated automatically to every published device of every member, so newly installed or restored devices unlock existing data as soon as another member device is online.

## 1.0.0

First public release of **Simple List**.

### Lists, To-Do and Notes
- Multiple lists with item name and check mark, drag reorder, completed section, bulk actions and undo.
- To-Do lists with due date and time, priorities, notes, subtasks, recurring tasks, snooze, local reminders and calendar month view.
- Notes with adaptive grid, search, private/shared filters, pinned notes, drag reorder, multi-select and full-height editor.
- Encrypted images and file attachments in notes (max 10 per note, 10 MB each).
- Custom list icons and colours, with a quick icon picker.

### Sharing and sync
- Google Sign-In and real-time Cloud Firestore sync.
- End-to-end encryption (AES-256-GCM) with per-device RSA keys held in the Android Keystore.
- Live invite links: whoever opens a list, to-do or note link joins as a participant and can add, edit and remove content, including note attachments.
- Plain text sharing for a quick copy without link.
- Participants management: tap the avatars or use the item menu to see participants, invite more or remove access; non-owners can leave the shared item.
- Optional Google Calendar sync for tasks with a due date.
- Automatic Google Drive App Data backup and restore of the personal recovery phrase.
- Persistent local guest mode without an account.

### App
- Floating bottom dock with a single "+" action and avatar access to Options.
- Material 3 Expressive UI with light, dark and AMOLED themes, accent palette and neutral white surfaces.
- 9 languages: Italian, English, French, German, Spanish, Russian, Chinese, Japanese and Polish.
- Local to-do notifications and optional in-app update checks from GitHub releases.
- Firestore security rules v2 in `firestore.rules`.
- Release build optimized with R8 minification and resource shrinking.
