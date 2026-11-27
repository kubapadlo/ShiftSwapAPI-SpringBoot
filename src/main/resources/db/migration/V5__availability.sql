create table availability
(
    id          bigserial primary key,
    user_id     bigint  not null references users (id) on delete cascade,
    day_of_week integer not null check (day_of_week between 1 and 7),
    from_time   time    not null,
    to_time     time    not null
);
