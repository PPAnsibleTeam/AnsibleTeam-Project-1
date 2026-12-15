begin;

do $$
begin
	if not exists (select 1 from log.migration where filename = '00006_drop_paid_at.sql') then

		alter table core.orders
		drop constraint ch_orders_paid_at;

		alter table core.orders
		drop column paid_at;

		insert into log.migration (version, filename)
		values ('00006', '00006_drop_paid_at.sql');
	end if;
end $$;

commit;
