alter table app_user
    add column block_past_month_mutations boolean not null default true;
