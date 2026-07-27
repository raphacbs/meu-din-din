alter table recurrence_rule add constraint uk_recurrence_id_user unique (id, user_id);

alter table transaction_entry add constraint fk_transaction_recurrence_tenant
    foreign key (recurrence_rule_id, user_id) references recurrence_rule (id, user_id);

alter table attachment_metadata add constraint uk_attachment_id_user unique (id, user_id);

alter table projection_snapshot add constraint uk_projection_id_user unique (id, user_id);
