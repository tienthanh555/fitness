create table exercises (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    name varchar(150) not null unique,
    muscle_group varchar(30) not null check (muscle_group in ('CHEST', 'BACK', 'SHOULDERS', 'ARMS', 'LEGS', 'CORE', 'CARDIO')),
    equipment varchar(30) not null check (equipment in ('BARBELL', 'DUMBBELL', 'CABLE', 'BODYWEIGHT', 'MACHINE')),
    difficulty varchar(20) not null check (difficulty in ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    tracking_type varchar(10) not null check (tracking_type in ('REPS', 'TIME')),
    instructions_json text not null,
    active boolean not null default true
);

create table workout_plans (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    user_id uuid not null references users(id),
    name varchar(150) not null,
    goal varchar(100) not null,
    description text,
    status varchar(20) not null check (status in ('DRAFT', 'ACTIVE', 'INACTIVE'))
);

create table workout_plan_days (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    plan_id uuid not null references workout_plans(id) on delete cascade,
    day_of_week varchar(10) not null check (day_of_week in ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    rest_day boolean not null default false,
    title varchar(100),
    constraint uq_workout_plan_day unique (plan_id, day_of_week)
);

create table workout_plan_exercises (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    plan_day_id uuid not null references workout_plan_days(id) on delete cascade,
    exercise_id uuid not null references exercises(id),
    display_order integer not null check (display_order >= 0),
    sets integer not null check (sets > 0 and sets <= 100),
    reps integer check (reps is null or (reps > 0 and reps <= 1000)),
    seconds integer check (seconds is null or (seconds > 0 and seconds <= 36000))
);

create table workout_day_completions (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    user_id uuid not null references users(id),
    plan_id uuid not null references workout_plans(id),
    scheduled_date date not null,
    completed_at timestamp with time zone not null,
    constraint uq_workout_completion_user_plan_date unique (user_id, plan_id, scheduled_date)
);

create unique index uq_workout_plan_active_user on workout_plans(user_id) where status = 'ACTIVE';
create index idx_exercises_active_name on exercises(active, name);
create index idx_workout_plans_user_status on workout_plans(user_id, status);
create index idx_workout_plan_days_plan on workout_plan_days(plan_id);
create index idx_workout_plan_exercises_day_order on workout_plan_exercises(plan_day_id, display_order);
create index idx_workout_completions_user_date on workout_day_completions(user_id, scheduled_date);

insert into exercises (id, created_at, updated_at, name, muscle_group, equipment, difficulty, tracking_type, instructions_json, active)
values
('20000000-0000-0000-0000-000000000001', now(), now(), 'Barbell Bench Press', 'CHEST', 'BARBELL', 'INTERMEDIATE', 'REPS', '["Lie flat on the bench.","Lower the bar to your chest.","Press the bar upward."]', true),
('20000000-0000-0000-0000-000000000002', now(), now(), 'Push-Up', 'CHEST', 'BODYWEIGHT', 'BEGINNER', 'REPS', '["Start in a high plank position.","Lower your chest with control.","Push back to the start."]', true),
('20000000-0000-0000-0000-000000000003', now(), now(), 'Incline Dumbbell Press', 'CHEST', 'DUMBBELL', 'INTERMEDIATE', 'REPS', '["Set the bench to an incline.","Press both dumbbells upward.","Lower them slowly to shoulder level."]', true),
('20000000-0000-0000-0000-000000000004', now(), now(), 'Lat Pulldown', 'BACK', 'CABLE', 'BEGINNER', 'REPS', '["Sit with your thighs secured.","Pull the bar toward your upper chest.","Return the bar with control."]', true),
('20000000-0000-0000-0000-000000000005', now(), now(), 'Barbell Deadlift', 'BACK', 'BARBELL', 'ADVANCED', 'REPS', '["Stand with the bar over your mid-foot.","Lift while keeping your back neutral.","Lower the bar under control."]', true),
('20000000-0000-0000-0000-000000000006', now(), now(), 'One-Arm Dumbbell Row', 'BACK', 'DUMBBELL', 'INTERMEDIATE', 'REPS', '["Support one hand on a bench.","Pull the dumbbell toward your hip.","Lower it slowly."]', true),
('20000000-0000-0000-0000-000000000007', now(), now(), 'Barbell Back Squat', 'LEGS', 'BARBELL', 'INTERMEDIATE', 'REPS', '["Place the bar across your upper back.","Lower your hips with control.","Drive through the floor to stand."]', true),
('20000000-0000-0000-0000-000000000008', now(), now(), 'Leg Press', 'LEGS', 'MACHINE', 'BEGINNER', 'REPS', '["Place your feet on the platform.","Lower the platform toward you.","Press without locking your knees."]', true),
('20000000-0000-0000-0000-000000000009', now(), now(), 'Romanian Deadlift', 'LEGS', 'BARBELL', 'INTERMEDIATE', 'REPS', '["Hold the bar close to your legs.","Push your hips backward.","Stand by driving your hips forward."]', true),
('20000000-0000-0000-0000-000000000010', now(), now(), 'Dumbbell Shoulder Press', 'SHOULDERS', 'DUMBBELL', 'INTERMEDIATE', 'REPS', '["Start with dumbbells at shoulder height.","Press them overhead.","Lower them with control."]', true),
('20000000-0000-0000-0000-000000000011', now(), now(), 'Dumbbell Lateral Raise', 'SHOULDERS', 'DUMBBELL', 'BEGINNER', 'REPS', '["Stand with dumbbells by your sides.","Raise your arms to shoulder height.","Lower them slowly."]', true),
('20000000-0000-0000-0000-000000000012', now(), now(), 'Barbell Biceps Curl', 'ARMS', 'BARBELL', 'BEGINNER', 'REPS', '["Stand with the bar in your hands.","Curl the bar toward your shoulders.","Lower it without swinging."]', true),
('20000000-0000-0000-0000-000000000013', now(), now(), 'Triceps Rope Pushdown', 'ARMS', 'CABLE', 'BEGINNER', 'REPS', '["Hold the rope at chest height.","Push it down until your arms extend.","Return slowly."]', true),
('20000000-0000-0000-0000-000000000014', now(), now(), 'Plank', 'CORE', 'BODYWEIGHT', 'BEGINNER', 'TIME', '["Place your elbows under your shoulders.","Keep your body in a straight line.","Breathe steadily while holding."]', true),
('20000000-0000-0000-0000-000000000015', now(), now(), 'Side Plank', 'CORE', 'BODYWEIGHT', 'INTERMEDIATE', 'TIME', '["Support your body on one forearm.","Keep your hips lifted.","Hold a straight line."]', true),
('20000000-0000-0000-0000-000000000016', now(), now(), 'Hanging Knee Raise', 'CORE', 'BODYWEIGHT', 'INTERMEDIATE', 'REPS', '["Hang from the bar with control.","Raise your knees toward your chest.","Lower them slowly."]', true),
('20000000-0000-0000-0000-000000000017', now(), now(), 'Walking Lunge', 'LEGS', 'BODYWEIGHT', 'BEGINNER', 'REPS', '["Stand tall with your feet together.","Step forward and lower your hips.","Push through the front foot to continue."]', true),
('20000000-0000-0000-0000-000000000018', now(), now(), 'Glute Bridge', 'LEGS', 'BODYWEIGHT', 'BEGINNER', 'REPS', '["Lie on your back with knees bent.","Lift your hips by squeezing your glutes.","Lower your hips slowly."]', true),
('20000000-0000-0000-0000-000000000019', now(), now(), 'Burpee', 'CARDIO', 'BODYWEIGHT', 'INTERMEDIATE', 'REPS', '["Squat and place your hands on the floor.","Jump your feet back to a plank.","Return and jump upward."]', true),
('20000000-0000-0000-0000-000000000020', now(), now(), 'Jumping Jack', 'CARDIO', 'BODYWEIGHT', 'BEGINNER', 'REPS', '["Stand with your feet together.","Jump while raising your arms and legs.","Return to the starting position."]', true);
