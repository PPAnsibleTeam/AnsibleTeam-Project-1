begin;

do $$
begin
    if not exists (select 1 from log.migration where filename = '00004_insert_test_data.sql') then
		
		with cte as(
			 select *
			 from (values
			 	('Kazan, 18 Kremlyovskaya St.'),
			 	('Moscow, 25 Pushkin St.'),
			 	('Kazan, 45 Chistopolskaya St.'),
			 	('Saint Petersburg, 40 Lomonosova St.')
			 ) as test(address_name)
		)
		insert into core.address (address_name)
		select cte.*
		from cte
		left join core.address a  on a.address_name = cte.address_name 
		where a.address_id is null;
		
		with cte as(
			 select *
			 from (values
					('Margherita', 'Classic pizza with tomato sauce, fresh mozzarella, and basil leaves', 700.00),
					('Pepperoni', 'Crispy pepperoni slices, melted mozzarella cheese, and rich tomato sauce', 800.00),
					('Four Cheese', 'A rich blend of mozzarella, cheddar, parmesan, and gorgonzola cheeses', 850.00),
					('Hawaiian', 'Sweet pineapple chunks, savory ham, mozzarella, and tomato sauce', 850.00),
					('BBQ Chicken', 'Grilled chicken breast, red onions, cilantro, mozzarella, and smoky BBQ sauce', 800.00),
					('Vegetarian', 'Bell peppers, mushrooms, black olives, red onions, and tomatoes on mozzarella', 750.00)
			 ) as test(menu_name, menu_desc, menu_price)
		)
		insert into core.menu (menu_name, menu_desc, menu_price)
		select cte.*
		from cte
		left join core.menu m  on m.menu_name = cte.menu_name 
		where m.menu_id  is null;
		
        insert into log.migration (version, filename)
        values ('00004', '00004_insert_test_data.sql');
    end if;
end $$;

commit;
