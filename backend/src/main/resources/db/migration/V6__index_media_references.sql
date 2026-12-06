-- Preserve conservative retention of UUIDs in legacy documents and in recoverable trash.
create function journal_document_ids(document jsonb) returns uuid[]
language sql immutable parallel safe strict as $$
    select coalesce(array_agg(distinct match[1]::uuid), '{}'::uuid[])
    from regexp_matches(document::text,
        '([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})', 'gi') as match
$$;

create index item_document_ids on item using gin (journal_document_ids(content));
create index board_document_ids on board using gin (journal_document_ids(content));
