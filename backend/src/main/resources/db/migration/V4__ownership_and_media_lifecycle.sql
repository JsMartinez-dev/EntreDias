-- Preserve all existing rows, including remote objects and their stable URLs.
alter table media add column state text not null default 'ready'
    check (state in ('uploading', 'ready', 'deleting'));
create index media_owner on media(owner);
create index media_collection on media(state, created_at);
create index board_expiration on board(deleted_at) where deleted_at is not null;
create index item_expiration on item(deleted_at) where deleted_at is not null;
create index access_attempt_expiration on access_attempt(since);

-- Clients generate item IDs locally. Their uniqueness belongs to the diary.
alter table item drop constraint item_pkey, add primary key(owner, id);
