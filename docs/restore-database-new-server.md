# Restore Ruventu on a new server

Use a fresh Docker Compose project and a fresh MySQL volume. Obtain the final
SQL dump privately from the project owner and keep it outside the checkout.
The dump selects `dant_ruventu` and drops tables. Keep the application offline
while restoring. Use the same Compose project name and both Compose files for
subsequent deployments.

Set `MYSQL_DATABASE=dant_ruventu` in the deployment environment and configure
the other variables required by `compose.yaml`, including the database credentials
and JWT secret. Restore any uploads stored separately from MySQL and configure
the original media service if applicable.

Run these commands from the checkout on the new server using Bash. If the
database check prints any value other than 0, stop and verify the target volume.

```bash
dc() { docker compose -p ruventu-new -f compose.yaml -f compose.restore.yaml "$@"; }
dc up -d --wait mysql
db() { dc exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot "$@"' mysql "$@"; }
db -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='dant_ruventu';"
```

After confirming an empty target, restore the dump. Resolve any import error
before starting the application. A failed import can leave partially restored
tables. Use a fresh volume for a retry.

```bash
db < /private/path/ruventu-db-1oSQE7.sql
db -N dant_ruventu -e "SELECT (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()), (SELECT COUNT(*) FROM don_hang), (SELECT COUNT(*) FROM ton_kho), (SELECT COUNT(*) FROM so_quy_thu_chi);"
```

The supplied dump yielded 61 tables, 2 orders, 9 inventory rows and 3 cashbook
rows before backend startup in the local MySQL 8.4.11 restore.

```bash
dc up -d --build --wait
dc ps
```

Check the product API, admin login, an existing order, inventory, cashbook
balances and media. Backend startup may add tables for the deployed version.
Point the reverse proxy to the new frontend only after these checks pass.
For an HTTPS deployment, set `AUTH_COOKIE_SECURE=true` in its environment.
