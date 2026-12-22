alter table link
    add column expires_at timestamptz null,
    add column click_count bigint not null default 0;
