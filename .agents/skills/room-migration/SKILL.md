---
name: room-migration
description: Change a Room entity, DAO or AppDatabase in Fun Phone without losing user data, with a version bump, an exported schema and a migration test. Use for any change under core/database or to a @Entity.
---

# Room migration

User data (cached contacts, notes, expenses, QR history and the password vault) must survive every
update. Convention: `docs/conventions/room-migrations.md`.

## Steps

1. Read `core/database/src/main/java/com/bookverse/contacts/data/db/AppDatabase.kt`: the current
   `version`, the `autoMigrations` list and the manual migrations.
2. Change the entity, the DAO and `AppDatabase` together.
3. Increase `version` by one. Prefer `AutoMigration(from = N, to = N + 1)`; add an `AutoMigrationSpec`
   for renames and deletions, and a manual `Migration` when data has to be transformed.
4. Never call `fallbackToDestructiveMigration*`: a ktlint rule and an agent hook block it.
5. Run `./gradlew :core:database:assembleDebug` (or `assembleCommunityDebug`) to export
   `core/database/schemas/com.bookverse.contacts.data.db.AppDatabase/<N + 1>.json`, and add that
   file to the change. Old schema files stay untouched.
6. Add a case to `core/database/src/androidTest/.../AppDatabaseMigrationTest.kt` that creates the
   database at the previous version with representative rows, migrates and checks that the rows
   survive with the right values.
7. Review the readers of the affected tables: backup, import and export utilities, workers and
   repositories.
8. Validate: unit tests of the affected modules and the instrumented migration test on an emulator
   (`./gradlew :core:database:connectedDebugAndroidTest`). If no emulator is available, say so.
