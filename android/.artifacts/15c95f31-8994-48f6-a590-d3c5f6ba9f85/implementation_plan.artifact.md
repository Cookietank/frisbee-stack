# Fix Exercise Swapping and Missing GIFs

This plan addresses the UI issue where the "Swap" button disappears after replacing an exercise and adds missing GIF demonstrations for key alternative exercises.

## Proposed Changes

### [UI Components]

#### [MODIFY] [MissionDetailScreen.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/ui/logger/MissionDetailScreen.kt)
- Refactor the exercise loop to anchor the "Swap" dropdown to the **prescribed exercise** from the mission template (`ex.name`).
- This ensures that even after a swap, the dropdown button remains visible and allows the user to switch back to the "Original" or choose another alternative.
- Update the dropdown menu items to always show the original mission exercise and all available alternatives defined in the library for that slot.

### [Domain Layer]

#### [MODIFY] [ExerciseLibrary.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/domain/ExerciseLibrary.kt)
- Add top-level definitions to `baseExercises` for common alternatives to ensure they have high-quality GIFs and descriptions:
    - **Walking Lunges**: Added with verified GIF `videos/1460-IZVHb27.gif`.
    - **Lying Leg Curls**: Added with verified GIF `videos/0586-17lJ1kr.gif`.
    - **Dumbbell RDL**: Added with verified GIF `videos/1459-rR0LJzx.gif`.
    - **Leg Press**: Added with verified GIF `videos/0739-iO09l6V.gif`.

## Verification Plan

### Manual Verification
- Deploy the app.
- Open a mission (e.g., "Bulgarian Split Squats").
- Swap "Bulgarian Split Squats" for "Walking Lunges".
- **Verify**: The "Swap" button should still be visible on the card.
- **Verify**: You should now see a GIF for "Walking Lunges".
- Use the dropdown to swap back to "Bulgarian Split Squats".
- **Verify**: The UI updates correctly and returns to the original state.
- Check "Nordic Hamstring Curls" -> "Lying Leg Curls" and verify the GIF appears.
