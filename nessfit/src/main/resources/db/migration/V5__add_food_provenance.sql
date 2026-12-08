alter table foods
    add column source_provider varchar(30) not null default 'INTERNAL',
    add column external_id varchar(200),
    add column source_url text,
    add column source_updated_at timestamp with time zone,
    add column last_imported_at timestamp with time zone;

alter table foods
    add constraint ck_foods_source_provider
        check (source_provider in ('INTERNAL', 'USDA', 'OPEN_FOOD_FACTS'));

create unique index uq_foods_source_external_id
    on foods(source_provider, external_id)
    where external_id is not null;

create index idx_foods_source_provider on foods(source_provider);
