alter table recurrence_rule add column end_date date;
alter table recurrence_rule add column generation_until_date date;

update recurrence_rule r
set generation_until_date = coalesce(
    (
        select t.due_date + 365
        from transaction_entry t
        where t.recurrence_rule_id = r.id
          and t.due_date is not null
        order by t.due_date asc
        limit 1
    ),
    r.next_occurrence_date + 365
)
where generation_until_date is null;

alter table recurrence_rule alter column generation_until_date set not null;

create unique index uk_transaction_group_due_date
    on transaction_entry (user_id, transaction_group_id, due_date);
