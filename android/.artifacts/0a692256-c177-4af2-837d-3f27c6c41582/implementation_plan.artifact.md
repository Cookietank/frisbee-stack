# Fix Calendar ViewModel Integration and Warnings

The goal is to resolve the `Unresolved reference 'viewModel'` error in `CalendarScreen.kt` by properly integrating `CalendarViewModel`. I will also address several lint warnings in both `CalendarScreen.kt` and `CalendarViewModel.kt`.

## Proposed Changes

### [app](file:///C:/Projects/frisbee-stack/android/app)

#### [MODIFY] [CalendarScreen.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/ui/calendar/CalendarScreen.kt)
- Add `viewModel: CalendarViewModel = viewModel()` as a parameter to the `CalendarScreen` composable.
- Add necessary imports: `androidx.lifecycle.viewmodel.compose.viewModel`, `androidx.compose.material.icons.automirrored.filled.DirectionsRun`, and `androidx.core.content.edit`.
- Update `SharedPreferences` usage to use the KTX `edit` extension.
- Use `Icons.AutoMirrored.Filled.DirectionsRun` instead of the deprecated `Icons.Default.DirectionsRun`.

#### [MODIFY] [CalendarViewModel.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/ui/calendar/CalendarViewModel.kt)
- Remove unused import `kotlinx.coroutines.withContext`.
- Add a missing trailing comma in the `CalendarEventEntity` constructor call.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:compileDebugKotlin` to verify the project builds successfully.

### Manual Verification
- Verify that the Calendar screen loads and successfully syncs native calendar events to the local database via the ViewModel.
