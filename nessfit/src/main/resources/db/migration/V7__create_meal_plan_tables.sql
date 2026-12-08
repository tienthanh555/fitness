alter table foods
    add constraint ck_foods_allergen_tags_length check (length(allergen_tags) <= 4000);

create table meal_plans (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    user_id uuid not null references users(id),
    start_date date not null,
    name varchar(150) not null,
    status varchar(20) not null check (status in ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    target_calories integer not null check (target_calories > 0),
    target_protein_grams numeric(8, 2) not null check (target_protein_grams >= 0),
    target_carbohydrates_grams numeric(8, 2) not null check (target_carbohydrates_grams >= 0),
    target_fat_grams numeric(8, 2) not null check (target_fat_grams >= 0),
    breakfast_percent integer not null check (breakfast_percent > 0 and breakfast_percent < 100),
    lunch_percent integer not null check (lunch_percent > 0 and lunch_percent < 100),
    dinner_percent integer not null check (dinner_percent > 0 and dinner_percent < 100),
    assistant_note text
);

create table meal_plan_days (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    plan_id uuid not null references meal_plans(id) on delete cascade,
    day_index integer not null check (day_index >= 0 and day_index <= 6),
    day_of_week varchar(10) not null check (day_of_week in ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    constraint uq_meal_plan_day_index unique (plan_id, day_index)
);

create table meal_plan_meals (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    day_id uuid not null references meal_plan_days(id) on delete cascade,
    meal_type varchar(20) not null check (meal_type in ('BREAKFAST', 'LUNCH', 'DINNER')),
    target_calories integer not null check (target_calories > 0),
    target_protein_grams numeric(8, 2) not null check (target_protein_grams >= 0),
    target_carbohydrates_grams numeric(8, 2) not null check (target_carbohydrates_grams >= 0),
    target_fat_grams numeric(8, 2) not null check (target_fat_grams >= 0),
    constraint uq_meal_plan_day_meal unique (day_id, meal_type)
);

create table meal_plan_items (
    id uuid primary key,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    meal_id uuid not null references meal_plan_meals(id) on delete cascade,
    food_id uuid not null references foods(id),
    display_order integer not null check (display_order >= 0),
    food_name_snapshot varchar(150) not null,
    quantity_grams numeric(10, 2) not null check (quantity_grams > 0 and quantity_grams <= 10000),
    calories numeric(10, 2) not null check (calories >= 0),
    protein_grams numeric(10, 2) not null check (protein_grams >= 0),
    carbohydrates_grams numeric(10, 2) not null check (carbohydrates_grams >= 0),
    fat_grams numeric(10, 2) not null check (fat_grams >= 0),
    constraint uq_meal_plan_item_order unique (meal_id, display_order)
);

create unique index uq_meal_plan_active_user on meal_plans(user_id) where status = 'ACTIVE';
create index idx_meal_plans_user_start on meal_plans(user_id, start_date);
create index idx_meal_plan_days_plan on meal_plan_days(plan_id, day_index);
create index idx_meal_plan_meals_day on meal_plan_meals(day_id, meal_type);
create index idx_meal_plan_items_meal on meal_plan_items(meal_id, display_order);
