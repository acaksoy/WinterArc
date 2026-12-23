# Winter Arc exercise library

The app's list lives in `app/src/main/java/io/github/acaksoy/winterarc/data/db/ExerciseCatalog.kt`; keep the two in step.

Each line is one exercise. In the app every variant is its own exercise, with its own records and history,
named like **Bench Press (Barbell)** or **Bench Press (Dumbbell)**. Bodyweight moves have no suffix.
The picker's search finds all of them by typing "bench" or "cable".

Equipment: Barbell, Dumbbell, Machine, Cable, Smith machine, EZ bar, Trap bar, Kettlebell, Bodyweight,
Weighted (bodyweight plus a belt or vest), Assisted (assisted machine).

## Chest
- Bench Press: Barbell · Dumbbell · Smith machine
- Incline Bench Press: Barbell · Dumbbell · Smith machine
- Decline Bench Press: Barbell · Dumbbell
- Close-Grip Bench Press: Barbell · Smith machine
- Floor Press: Barbell · Dumbbell
- Chest Press: Machine
- Incline Chest Press: Machine
- Chest Fly: Dumbbell · Cable · Machine
- Incline Chest Fly: Dumbbell · Cable
- Low-to-High Fly: Cable
- Push-up: Bodyweight · Weighted
- Dips: Bodyweight · Weighted · Assisted
- Pullover: Dumbbell
- Decline Chest Press: Machine
- High-to-Low Fly: Cable
- Incline Push-up: Bodyweight
- Decline Push-up: Bodyweight
- Diamond Push-up: Bodyweight

## Shoulders
- Overhead Press: Barbell
- Shoulder Press: Dumbbell · Machine · Smith machine
- Arnold Press: Dumbbell
- Landmine Press: Barbell
- Lateral Raise: Dumbbell · Cable · Machine
- Front Raise: Dumbbell · Cable · Barbell
- Reverse Fly: Dumbbell · Cable · Machine
- Face Pull: Cable
- Upright Row: Barbell · Dumbbell · Cable
- Shrug: Barbell · Dumbbell · Machine · Trap bar
- Push Press: Barbell
- Y-Raise: Dumbbell · Cable
- External Rotation: Cable · Dumbbell

## Back
- Deadlift: Barbell · Trap bar
- Rack Pull: Barbell
- Pull-up: Bodyweight · Weighted · Assisted
- Chin-up: Bodyweight · Weighted · Assisted
- Lat Pulldown: Cable · Machine
- Close-Grip Lat Pulldown: Cable
- Single-Arm Lat Pulldown: Cable
- Straight-Arm Pulldown: Cable
- Bent-over Row: Barbell · Dumbbell · Smith machine
- Pendlay Row: Barbell
- One-Arm Row: Dumbbell · Cable
- T-Bar Row: Barbell · Machine
- Seated Row: Cable · Machine
- Chest-Supported Row: Dumbbell · Machine
- Inverted Row: Bodyweight
- Back Extension: Bodyweight · Weighted · Machine
- Good Morning: Barbell
- High Row: Machine · Cable
- Low Row: Machine
- Seal Row: Barbell · Dumbbell
- Meadows Row: Barbell
- Neutral-Grip Pull-up: Bodyweight · Weighted
- Lat Pullover: Machine
- Superman: Bodyweight

## Biceps
- Biceps Curl: Barbell · EZ bar · Dumbbell · Cable · Machine
- Hammer Curl: Dumbbell · Cable
- Preacher Curl: EZ bar · Dumbbell · Machine
- Incline Curl: Dumbbell
- Concentration Curl: Dumbbell
- Behind-the-Body Curl: Cable
- Reverse Curl: Barbell · EZ bar · Cable
- Spider Curl: Dumbbell · EZ bar
- Zottman Curl: Dumbbell
- Overhead Curl: Cable

## Triceps
- Triceps Pushdown: Cable
- Rope Pushdown: Cable
- Overhead Triceps Extension: Dumbbell · Cable · EZ bar
- Skull Crusher: EZ bar · Barbell · Dumbbell
- Triceps Kickback: Dumbbell · Cable
- Triceps Extension: Machine
- Triceps Dip: Machine
- Single-Arm Pushdown: Cable
- Bench Dip: Bodyweight
- JM Press: Barbell

## Forearms and grip
- Wrist Curl: Barbell · Dumbbell
- Reverse Wrist Curl: Dumbbell
- Farmer's Carry: Dumbbell · Trap bar

## Quads
- Back Squat: Barbell
- Front Squat: Barbell
- Squat: Smith machine
- Hack Squat: Machine
- Pendulum Squat: Machine
- Belt Squat: Machine
- Goblet Squat: Dumbbell · Kettlebell
- Leg Press: Machine
- Single-Leg Leg Press: Machine
- Bulgarian Split Squat: Dumbbell · Barbell · Smith machine
- Lunge: Dumbbell · Barbell
- Walking Lunge: Dumbbell
- Step-up: Dumbbell
- Leg Extension: Machine
- Bodyweight Squat: Bodyweight
- Box Squat: Barbell
- Split Squat: Dumbbell
- Reverse Lunge: Dumbbell · Barbell
- Lateral Lunge: Dumbbell
- Sissy Squat: Bodyweight
- Wall Sit: Bodyweight

## Hamstrings
- Romanian Deadlift: Barbell · Dumbbell
- Stiff-Leg Deadlift: Barbell · Dumbbell
- Lying Leg Curl: Machine
- Seated Leg Curl: Machine
- Standing Leg Curl: Machine
- Nordic Curl: Bodyweight
- Single-Leg Romanian Deadlift: Dumbbell
- Glute-Ham Raise: Bodyweight

## Glutes and hips
- Hip Thrust: Barbell · Machine · Smith machine
- Glute Bridge: Barbell · Bodyweight
- Glute Kickback: Cable · Machine
- Sumo Deadlift: Barbell
- Kettlebell Swing: Kettlebell
- Hip Abduction: Machine · Cable
- Hip Adduction: Machine
- Pull-Through: Cable
- Single-Leg Hip Thrust: Bodyweight
- Reverse Hyperextension: Machine

## Calves
- Standing Calf Raise: Machine · Smith machine · Dumbbell
- Seated Calf Raise: Machine
- Calf Press: Machine
- Single-Leg Calf Raise: Dumbbell
- Donkey Calf Raise: Machine
- Tibialis Raise: Bodyweight

## Core
- Plank: Bodyweight
- Side Plank: Bodyweight
- Crunch: Bodyweight · Machine
- Kneeling Crunch: Cable
- Hanging Leg Raise: Bodyweight
- Hanging Knee Raise: Bodyweight
- Captain's Chair Leg Raise: Bodyweight
- Ab Wheel Rollout: Bodyweight
- Decline Sit-up: Bodyweight · Weighted
- Russian Twist: Dumbbell
- Woodchopper: Cable
- Pallof Press: Cable
- Dead Bug: Bodyweight
- Sit-up: Bodyweight
- Lying Leg Raise: Bodyweight
- Reverse Crunch: Bodyweight
- Bicycle Crunch: Bodyweight
- Mountain Climber: Bodyweight
- Toes-to-Bar: Bodyweight
- V-up: Bodyweight
- Side Bend: Dumbbell
- Bird Dog: Bodyweight

## What happens to the 27 exercises you already have

They are renamed to their variant so nothing is duplicated, and their history and notes stay.
Only the original starter names are renamed; an exercise you created yourself is never touched.

| Now | Becomes |
| --- | --- |
| Bench Press | Bench Press (Barbell) |
| Incline Dumbbell Press | Incline Bench Press (Dumbbell) |
| Chest Fly | Chest Fly (Dumbbell) |
| Push-up | Push-up |
| Dips | Dips |
| Shoulder Press | Shoulder Press (Dumbbell) |
| Lateral Raise | Lateral Raise (Dumbbell) |
| Face Pull | Face Pull (Cable) |
| Deadlift | Deadlift (Barbell) |
| Romanian Deadlift | Romanian Deadlift (Barbell) |
| Lat Pulldown | Lat Pulldown (Cable) |
| Pull-up | Pull-up |
| Barbell Row | Bent-over Row (Barbell) |
| Seated Cable Row | Seated Row (Cable) |
| Biceps Curl | Biceps Curl (Dumbbell) |
| Preacher Curl | Preacher Curl (EZ bar) |
| Hammer Curl | Hammer Curl (Dumbbell) |
| Triceps Pushdown | Triceps Pushdown (Cable) |
| Skull Crusher | Skull Crusher (EZ bar) |
| Squat | Back Squat (Barbell) |
| Leg Press | Leg Press (Machine) |
| Leg Extension | Leg Extension (Machine) |
| Leg Curl | Lying Leg Curl (Machine) |
| Hip Thrust | Hip Thrust (Barbell) |
| Calf Raise | Standing Calf Raise (Machine) |
| Plank | Plank |
| Cable Crunch | Kneeling Crunch (Cable) |

Version 1.6 renames **Rear Delt Fly** to **Reverse Fly** the same way: history and notes stay.

## Left out on purpose

- Cardio (running, rowing machine, bike): the app tracks kg × reps, not time or distance.
- Stretching and mobility drills: no weight or reps to beat.
- Olympic lifts (clean, snatch): rare in a regular gym. Easy to add if you want them.
