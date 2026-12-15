FROM postgres:17

COPY db/postgres/pg_hba.conf /etc/postgresql/pg_hba.conf
COPY db/postgres/init-roles.sql /docker-entrypoint-initdb.d/01-init-roles.sql
COPY db/postgres/entrypoint.sh /usr/local/bin/entrypoint.sh

RUN chown postgres:postgres /etc/postgresql/pg_hba.conf && \
    chmod 600 /etc/postgresql/pg_hba.conf && \
    chmod +x /usr/local/bin/entrypoint.sh

ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]
