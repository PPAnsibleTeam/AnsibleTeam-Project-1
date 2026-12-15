begin;

do $$
begin
	if not exists (select 1 from log.migration where filename = '00005_add_paid_at.sql') then
		
		alter table core.orders
		add paid_at timestamp;
		
		alter table core.orders
		add constraint ch_orders_paid_at
		check (paid_at >= order_insdt);
		
		insert into log.migration (version, filename)
		values ('00005', '00005_add_paid_at.sql');
	end if;
end $$;

commit;

