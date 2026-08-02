# Polish and Content Fixes

This plan addresses a variety of user-reported issues ranging from missing content (GIFs) to UI polish and logic refinements in the training engine.

## User Review Required

> [!NOTE]
> The Nordic Hamstring Curl GIF is being mapped to "Assisted Prone Hamstring" which is the closest visual match in the dataset.

## Proposed Changes

### [Content & Library]

#### [MODIFY] [ExerciseLibrary.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/domain/ExerciseLibrary.kt)
- **Nordic Hamstring Curls**: Add verified GIF URL `videos/0016-VedGSby.gif`.
- **Barbell Deadlift**: Add `Trap Bar Deadlift` and `Dumbbell RDL` as alternatives so the "Swap" button appears.

### [Training Engine]

#### [MODIFY] [TrainingEngine.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/domain/TrainingEngine.kt)
- **Sunday Logic**: Change default Sunday mission from "Match Day / Rest" to "Rest Day" with `MissionType.RECOVERY`.
- **Tournament Integration**: Add explicit handling for `daysUntilNextTournament == 0` to set the mission to "Tournament Day" with `MissionType.TOURNAMENT`.
- **Description Polish**: Remove the `[P1]` (priority) prefix from training session descriptions to reduce clutter.

### [UI Components]

#### [MODIFY] [MissionDetailScreen.kt](file:///C:/Projects/frisbee-stack/android/app/src/main/java/com/example/frisbeetraining/ui/logger/MissionDetailScreen.kt)
- **Formatting**: Replace underscores with spaces when displaying the mission type (e.g., "TEAM TRAINING" instead of "TEAM_TRAINING").
- **Celebration Animation**:
    - Update `AnimatedVisibility` to use `slideInVertically` from the bottom and `slideOutVertically` through the top.
    - Add a `ConfettiOverlay` component that renders colorful falling particles during the celebration.

## Verification Plan

### Manual Verification
- **GIFs**: Verify Nordic Hamstring Curls now shows an animation.
- **Swapping**: Verify Barbell Deadlift now has a "Swap" button.
- **Sunday**: Verify a Sunday without a match shows as a "Rest Day" and not a "Tournament".
- **Tournament**: Add a tournament to the calendar for "Today" and verify the mission title changes to "Tournament Day".
- **Animation**: Complete a mission and verify the new swipe motion and confetti effect.
- **Text**: Verify "TEAM TRAINING" is displayed without an underscore.
