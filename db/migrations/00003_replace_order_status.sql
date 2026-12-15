begin;

do $$
begin
	if not exists (select 1 from log.migration where filename = '00003_replace_order_status.sql') then

		alter table core.orders
		drop constraint if exists ck_orders_status;

		alter table core.orders
		add constraint ck_orders_status
		check (order_status in ('link_ready', 'completed', 'cancelled'));
		
		alter table core.orders
		alter column order_status set default 'link_ready';

		update core.orders
		set order_status = 'link_ready'
		where order_status = 'new';

		insert into log.migration (version, filename)
		values ('00003', '00003_replace_order_status.sql');
	end if;
end $$;

commit;

