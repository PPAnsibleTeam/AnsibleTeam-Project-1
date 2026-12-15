FROM postgres:17

COPY db/scripts/migrate.sh /migrate.sh
COPY db/migrations /migrations

RUN chmod +x /migrate.sh

ENTRYPOINT ["bash", "/migrate.sh", "/migrations"]
