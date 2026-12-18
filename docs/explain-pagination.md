# EXPLAIN: keyset pagination index

Index under test (from `V1__init.sql`):

```sql
create index jobs_tenant_status_created_idx
    on jobs (tenant_id, status, created_at desc, id desc);
```

Query (`JobRepository.findFirstPage`):

```sql
select * from jobs
where tenant_id = 1
  and status = 'PENDING'
order by created_at desc, id desc
limit 21;
```

## Dataset

```sql
insert into tenants (name, api_key_hash) values ('explain-tenant', 'not-a-real-hash');

insert into jobs (tenant_id, type, payload, status, created_at, updated_at)
select 1, 'SLEEP', '{}'::jsonb,
       (array['PENDING','RUNNING','SUCCEEDED','FAILED','DEAD'])[1 + (g % 5)],
       now() - (g || ' seconds')::interval,
       now() - (g || ' seconds')::interval
from generate_series(1, 50000) g;

analyze jobs;
```

50,000 jobs, 10,000 of them `PENDING` for tenant 1.

## Before the index

```sql
drop index jobs_tenant_status_created_idx;

explain (analyze, buffers)
select * from jobs
where tenant_id = 1 and status = 'PENDING'
order by created_at desc, id desc
limit 21;
```

```
 Limit  (cost=1627.78..1627.83 rows=21 width=574) (actual time=5.227..5.233 rows=21 loops=1)
   Buffers: shared hit=613
   ->  Sort  (cost=1627.78..1652.88 rows=10042 width=574) (actual time=5.224..5.228 rows=21 loops=1)
         Sort Key: created_at DESC, id DESC
         Sort Method: top-N heapsort  Memory: 27kB
         Buffers: shared hit=613
         ->  Seq Scan on jobs  (cost=0.00..1357.03 rows=10042 width=574) (actual time=0.007..4.358 rows=10000 loops=1)
               Filter: ((tenant_id = 1) AND ((status)::text = 'PENDING'::text))
               Rows Removed by Filter: 40002
               Buffers: shared hit=607
 Planning Time: 0.836 ms
 Execution Time: 5.275 ms
```

Reads the whole table (50,002 rows), discards 40,002, sorts 10,000 to keep 21.

## After the index

```sql
create index jobs_tenant_status_created_idx
    on jobs (tenant_id, status, created_at desc, id desc);
analyze jobs;
```

```
 Limit  (cost=0.41..3.73 rows=21 width=574) (actual time=0.054..0.063 rows=21 loops=1)
   Buffers: shared hit=5 read=3
   ->  Index Scan using jobs_tenant_status_created_idx on jobs  (cost=0.41..1595.70 rows=10108 width=574) (actual time=0.053..0.060 rows=21 loops=1)
         Index Cond: ((tenant_id = 1) AND ((status)::text = 'PENDING'::text))
         Buffers: shared hit=5 read=3
 Planning Time: 0.932 ms
 Execution Time: 0.089 ms
```

Reads 21 rows in index order and stops. No sort node, no table-wide scan.

## Result

| | Plan | Rows touched | Buffers | Execution time |
|---|---|---|---|---|
| Without index | Seq Scan + top-N Sort | 50,002 scanned, 40,002 filtered out | 613 | 5.275 ms |
| With index | Index Scan | 21 | 8 | 0.089 ms |

~59x faster on 50k rows, and the gap grows with table size: the seq-scan plan is O(table), the index plan is O(limit).

## Notes

- The query must filter on `tenant_id` and `status` **and** order by `created_at desc, id desc` for this index to be used. The old `order by id asc` could not use it.
- `id` is the tiebreaker: `created_at` alone is not unique, and duplicates would be skipped across pages.
- Seed data left in the local dev database; remove with:
  `delete from jobs where tenant_id = 1; delete from tenants where id = 1;`
