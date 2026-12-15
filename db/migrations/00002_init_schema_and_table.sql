begin;

do $$
begin
    if not exists (select 1 from log.migration where filename = '00002_init_schema_and_table.sql') then

        create schema if not exists core;
		create schema if not exists bot;
		
		create table if not exists core.account(
			account_id bigserial primary key,
			account_login varchar(25) not null,
			account_phone varchar(12),
			account_role varchar(10) not null default 'user',
			account_insdt timestamp not null default now(),
			account_upddt timestamp not null default now(),
			account_deleted boolean not null default false,
			account_deldt timestamp
			constraint ck_account_role check (
				account_role in ('admin', 'manager', 'user')
			)
		);
		
		create unique index if not exists uq_account_login_active
		on core.account (account_login)
		where account_deleted = false;
		
		create table if not exists  bot.telegram_account(
			telegram_account_id bigserial primary key,
			account_id bigint not null references core.account(account_id),
			telegram_username varchar(120),
			telegram_userid bigint not null,
			telegram_insdt timestamp not null default now(),
			telegram_upddt timestamp not null default now(),
			telegram_deleted boolean not null default false,
			telegram_deldt timestamp
		);
		
		create index if not exists idx_telegram_account_account_id
		on bot.telegram_account (account_id);
		
		create unique index if not exists uq_telegram_account_userid_active
		on bot.telegram_account (telegram_userid)
		where telegram_deleted = false;
		
		
		
		create table if not exists core.address (
			address_id bigserial primary key,
			address_name varchar(500) not null,
			address_insdt timestamp not null default now(),
			address_upddt timestamp not null default now(),
			address_deleted boolean not null default false,
			address_deldt timestamp
		);
		
		create table if not exists core.menu (
			menu_id bigserial primary key,
			menu_name varchar(250) not null,
			menu_price numeric(12, 2) not null,
			menu_desc varchar(500),
			menu_insdt timestamp not null default now(),
			menu_upddt timestamp not null default now(),
			menu_deleted boolean not null default false,
			menu_deldt timestamp,
			constraint ck_menu_price check (menu_price >= 0)
		);
		
		
		create table if not exists core.orders (
			order_id bigserial primary key,
			account_id bigint not null references core.account(account_id),
			address_id bigint not null references core.address(address_id),
			order_status varchar(30) not null default 'new',
			order_total numeric(12, 2) not null default 0,
			order_comment varchar(500),
			order_insdt timestamp not null default now(),
			order_upddt timestamp not null default now(),
			order_deleted boolean not null default false,
			order_deldt timestamp,
			constraint ck_orders_total check (order_total >= 0),
			constraint ck_orders_status check (
				order_status in ('new',  'completed', 'cancelled') -- link_ready, completed, cancelled
			)
		);
		
		create index if not exists idx_orders_account_id
		on core.orders (account_id);
		

		create table if not exists core.order_item (
			order_item_id bigserial primary key,
			order_id bigint not null references core.orders(order_id),
			menu_id bigint not null references core.menu(menu_id),
			item_qty integer not null default 1,
			item_price numeric(12, 2) not null,
			item_insdt timestamp not null default now(),
			item_upddt timestamp not null default now(),
			item_deleted boolean not null default false,
			item_deldt timestamp,
			constraint ck_order_item_qty check (item_qty > 0),
			constraint ck_order_item_price check (item_price >= 0)
		);
		
		create index if not exists idx_order_item_order_id
		on core.order_item (order_id);
		
		create index if not exists idx_order_item_menu_id
		on core.order_item (menu_id);

        insert into log.migration (version, filename)
        values ('00002', '00002_init_schema_and_table.sql');
    end if;
end $$;

commit;
