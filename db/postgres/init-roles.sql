\getenv migrator_pass MIGRATOR_PASSWORD
\getenv bot_pass BOT_PASSWORD
\getenv repl_pass REPLICATOR_PASSWORD

create role migrator with login password :'migrator_pass';
create role app_bot with login password :'bot_pass';
create role replicator with replication login password :'repl_pass';

create schema if not exists core authorization migrator;
create schema if not exists bot authorization migrator;
create schema if not exists log authorization migrator;

grant usage on schema core, bot to app_bot;

alter default privileges for role migrator in schema core, bot
grant select, insert, update on tables to app_bot;

alter default privileges for role migrator in schema core, bot
grant usage, select on sequences to app_bot;

select format('grant all privileges on database %I to migrator;', current_database()) \gexec
select format('grant connect on database %I to app_bot;', current_database()) \gexec
