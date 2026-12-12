# Wire generates the settings model for Android and iOS

Follows [ADR 0001](0001-ios-with-kotlin-multiplatform.md).

## Decision

- `core:datastore-proto` is a KMP module with Android, `iosArm64`, and `iosSimulatorArm64` targets.
- [Wire](https://github.com/square/wire) 7.2.2 generates Kotlin from `user_preferences.proto` in `commonMain`.
  Wire replaces protobuf-javalite and the protobuf Gradle plugin.
- `UserPreferencesSerializer` is an `OkioSerializer`.
  `userPreferencesDataStore` creates the `DataStore` through `OkioStorage` and a `ReplaceFileCorruptionHandler`.
- Android keeps the file at `filesDir/datastore/user_preferences.pb`.
- `UserPreferencesSerializerTest` holds the bytes that `protoc` 4.36.2 writes for a settings object
  with every field set.
  The test decodes those bytes, encodes the same object to the same bytes,
  and skips the reserved field 2.

## Reason

The official DataStore KMP support covers only Preferences.
protobuf-javalite runs only on the JVM.
Wire writes the same protobuf binary format, so the settings of release 1.3.0 read without a migration.

## Consequence

- Wire generates properties with the proto field names, for example `visible_white_keys`.
- Wire messages are immutable. Code changes a message with `copy`, not with a builder.
- A Kotlin enum cannot hold an unknown proto3 value.
  Wire decodes an unknown value as the `*_UNSPECIFIED` constant and keeps the raw value in `unknownFields`.
- The module has no R8 keep rules. Wire generates adapters and uses no reflection.
