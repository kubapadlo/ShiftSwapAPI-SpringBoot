create table reports
(
    id         bigserial primary key,
    month      varchar(7)  not null,
    status     varchar(20) not null check (status in ('PENDING', 'DONE', 'FAILED')),
    file_key   varchar(255),
    created_at timestamp   not null
);
