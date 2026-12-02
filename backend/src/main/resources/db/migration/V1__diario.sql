create table account(id uuid primary key, email text not null unique, password_hash text not null, recovery_hash text not null, epoch int not null default 0);
create table journal_year(owner uuid references account, year int not null check(year between 1 and 9999), primary key(owner,year));
create table board(owner uuid not null,year int not null,month int not null check(month between 1 and 12),version bigint not null default 0,content jsonb not null default '{}',deleted_at timestamptz,primary key(owner,year,month),foreign key(owner,year) references journal_year);
create table item(id uuid primary key,owner uuid not null,year int not null,month int not null,kind text not null,version bigint not null default 1,content jsonb not null,deleted_at timestamptz,created_at timestamptz default now(),foreign key(owner,year,month) references board);
create index item_board on item(owner,year,month);
create table media(id uuid primary key, owner uuid not null references account, mime text not null,size int not null, bytes bytea, created_at timestamptz default now());
create table invitation(hash text primary key, created_at timestamptz default now());

