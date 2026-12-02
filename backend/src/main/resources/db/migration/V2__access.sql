alter table invitation add column used boolean not null default false;
create table access_attempt(address text primary key, attempts int not null, since timestamptz not null);

