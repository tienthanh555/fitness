alter table user_health_profiles
    add column allergies text not null default '';

alter table foods
    add column allergen_tags text not null default '';
