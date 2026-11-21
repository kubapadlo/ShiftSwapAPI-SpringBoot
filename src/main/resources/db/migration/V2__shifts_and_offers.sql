create table shifts
(
    id          bigserial primary key,
    employee_id bigint    not null references users (id),
    starts_at   timestamp not null,
    ends_at     timestamp not null,
    version     bigint    not null default 0
);

create table shift_offers
(
    id            bigserial primary key,
    shift_id      bigint      not null references shifts (id) on delete cascade,
    offered_by_id bigint      not null references users (id),
    taken_by_id   bigint references users (id),
    status        varchar(20) not null check (status in ('OPEN', 'TAKEN')),
    version       bigint      not null default 0,
    created_at    timestamp   not null
);

-- ------indexing------
create index idx_shifts_employee_starts_at on shifts (employee_id, starts_at);
create index idx_shift_offers_status on shift_offers (status);
