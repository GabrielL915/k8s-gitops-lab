create table link (
    id bigint generated always as identity primary key,
    code varchar(16) not null constraint link_code_key unique,
    target_url varchar(2048) not null,
    created_at timestamptz not null
);
