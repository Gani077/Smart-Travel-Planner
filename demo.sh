#!/bin/bash
# Render Free guest deployment. No registration, real accounts or durable records.
set -eu
umask 077
dir=$(mktemp -d)
secret() { od -An -N32 -tx1 /dev/urandom | tr -d ' \n'; }
export JWT_SECRET=$(secret)
export DB_USER=planner
export DB_PASSWORD=$(secret)
export DB_URL='jdbc:mysql://127.0.0.1:3306/travel_planner?sslMode=DISABLED&allowPublicKeyRetrieval=true'
export FRONTEND_URL="${RENDER_EXTERNAL_URL:-http://localhost:8080}"
opts=(--no-defaults --datadir="$dir/data" --skip-log-bin --performance-schema=OFF --innodb-buffer-pool-size=24M --innodb-log-buffer-size=2M --innodb-redo-log-capacity=16M --innodb-flush-log-at-trx-commit=2 --table-open-cache=128 --table-definition-cache=400 --max-connections=12 --mysqlx=OFF --bind-address=127.0.0.1 --socket="$dir/sql.sock" --pid-file="$dir/sql.pid" --secure-file-priv=NULL)
mysqld "${opts[@]}" --initialize-insecure
mysqld "${opts[@]}" &
db=$!
for i in {1..90}; do
    kill -0 "$db"
    if mysql --no-defaults -S "$dir/sql.sock" -uroot -e 'SELECT 1' >/dev/null 2>&1; then break; fi
    sleep 1
done
mysql --no-defaults -S "$dir/sql.sock" -uroot <<SQL
CREATE DATABASE travel_planner CHARACTER SET utf8mb4;
CREATE USER 'planner'@'127.0.0.1' IDENTIFIED BY '$DB_PASSWORD';
GRANT SELECT,INSERT,UPDATE,DELETE,CREATE,REFERENCES,INDEX ON travel_planner.* TO 'planner'@'127.0.0.1';
ALTER USER 'root'@'localhost' ACCOUNT LOCK;
SQL
exec /opt/java/openjdk/bin/java -Xms40m -Xmx145m -Xss512k -XX:ActiveProcessorCount=2 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -jar /app/planner.jar
