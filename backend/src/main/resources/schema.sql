-- Hibernate's community SQLite dialect emits no foreign keys, and SQLite cannot add one to an
-- existing table (ALTER TABLE ... ADD CONSTRAINT is unsupported), so ddl-auto cannot produce the
-- card -> app_user constraint. The schema is therefore explicit, and ddl-auto is off.
-- PRAGMA foreign_keys = ON (set per connection in application.yml) enforces these references.

create table if not exists app_user (
    id            integer primary key,
    created_at    timestamp    not null,
    display_name  varchar(60)  not null,
    email         varchar(254) not null unique,
    password_hash varchar(255) not null
);

create table if not exists card (
    id               integer primary key,
    access_code_hash varchar(255)  not null,
    created_at       timestamp     not null,
    message          varchar(2000) not null,
    open_count       integer       not null,
    opened_at        timestamp,
    recipient_email  varchar(254)  not null,
    recipient_name   varchar(80)   not null,
    share_token      varchar(64)   not null,
    template         varchar(20)   not null default 'CLASSIC',
    language         varchar(5)    not null default 'EN',
    font             varchar(20)   not null default 'ELEGANT',
    sender_id        bigint        not null references app_user (id)
);

create unique index if not exists idx_card_share_token on card (share_token);

-- Neither the foreign key nor the dashboard query gets an index from SQLite.
create index if not exists idx_card_sender on card (sender_id);
