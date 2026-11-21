create table users
(
    id            bigserial primary key,
    email         varchar(255) not null unique,
    password_hash varchar(255) not null,
    name          varchar(100) not null,
    role          varchar(20)  not null check (role in ('MANAGER', 'EMPLOYEE'))
);

create table refresh_tokens
(
    id         bigserial primary key,
    user_id    bigint      not null references users (id) on delete cascade,
    token      varchar(36) not null unique,
    expires_at timestamp   not null
);
