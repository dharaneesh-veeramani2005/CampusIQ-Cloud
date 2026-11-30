# Deployment: local MySQL and AWS EC2/RDS

The deliverable prepares deployment; it does not create AWS resources or assert a live deployment. Running the infrastructure template incurs charges. The reference topology is one EC2 instance and one RDS MySQL instance; it is intentionally not a high-availability design.

## Local MySQL using Docker Compose

Install Docker with Compose. Set these environment variables (or place them in a local ignored `.env`): `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD`. Generate independent random secrets, for example with `openssl rand -base64 48`; use a password manager if OpenSSL is unavailable. Do not reuse the demo password.

```bash
docker compose up --build -d
docker compose logs -f app
```

Open http://localhost:8080 and sign in with your bootstrap administrator. Create a department, faculty and student accounts, a course, an offering, then enroll students. MySQL persists in `mysql_data`. `docker compose down` retains data; **do not add `-v` unless you intend to delete the database**.

The local container network uses `sslMode=REQUIRED` with MySQL's generated certificate. This encrypts transport but does not verify the certificate's identity. Production uses `VERIFY_IDENTITY` and the RDS CA truststore instead.

## Reference AWS infrastructure

`deploy/infrastructure.yml` creates a VPC, an internet gateway, a public application subnet, two isolated database subnets, EC2, an Elastic IP, security groups, an SSM instance role, and encrypted RDS MySQL storage. RDS has managed master credentials, seven-day backups, deletion protection, and a snapshot deletion policy. Its port 3306 accepts traffic only from the application security group. The application exposes 80/443; port 8080 and SSH are not public. The EC2 metadata service requires IMDSv2.

The template selects MySQL family 8.4 and the latest AL2023 AMI from SSM. Confirm regional engine-version/instance-class availability and inspect a CloudFormation change set before executing it. Static checks cannot guarantee service availability or account quotas. The template does not install a deployed application, configure a real DNS name, or issue its TLS certificate; those environment-specific steps are below.

```bash
aws cloudformation validate-template --template-body file://deploy/infrastructure.yml
aws cloudformation create-change-set \
  --stack-name campusiq \
  --change-set-name initial-review \
  --change-set-type CREATE \
  --template-body file://deploy/infrastructure.yml \
  --parameters ParameterKey=AdminEmail,ParameterValue=YOUR_CONTACT_EMAIL \
  --capabilities CAPABILITY_IAM
```

Review the change set and costs in your AWS account before executing it. This guide does not execute it for you. The template has no SSH ingress; connect using AWS Systems Manager Session Manager. The managed SSM role does not grant your app arbitrary Secrets Manager access.

## Install the tested application

1. Build and test with JDK 21 and Maven 3.9+: `mvn -f backend/pom.xml clean verify`.
2. Transfer the resulting `backend/target/campusiq-1.0.0.jar` and the `deploy` files to the instance using your approved artifact transfer mechanism, such as a private S3 object and a narrowly scoped temporary download. Check its SHA-256 after transfer.
3. Install the JAR as `/opt/campusiq/campusiq.jar`, owned by root and readable by group `campusiq`. The template's user data creates this system user and installs Java, Python and Nginx.
4. Retrieve the RDS master password using an authorized operator account and the `DatabaseAdminSecret` stack output. Connect from EC2 using a MySQL client and TLS. Use the current AWS RDS CA bundle to verify the RDS endpoint.
5. Edit `deploy/provision-db.sql` privately with two independent passwords and run it as the RDS administrator. It creates a migration account with schema permissions and an application account with only CRUD permissions on the application database. Do not use the master account for the app.
6. Run `sudo bash deploy/import-rds-ca.sh /etc/campusiq/rds-truststore.p12`. The script downloads the official RDS CA bundle and imports each certificate into a Java truststore. Its `changeit` password protects only a public CA bundle; it is not a database secret.
7. Copy `deploy/runtime.env.example` to `/etc/campusiq/runtime.env`, replace every example value, and add `SPRING_FLYWAY_USER=campusiq_migrate` and `SPRING_FLYWAY_PASSWORD` with the migration password. Set owner `root:campusiq` and mode `0640`. Avoid putting secrets in shell history. Use your organization's secret manager to provision/rotate this file; no AWS access keys belong in source.
8. Configure `DB_URL` with the exact RDS endpoint and `sslMode=VERIFY_IDENTITY`. The example includes the truststore configuration. Keep `SERVER_ADDRESS=127.0.0.1` so only the local reverse proxy reaches the Java port.
9. Install `deploy/campusiq.service` to `/etc/systemd/system/campusiq.service`, then `sudo systemctl daemon-reload` and `sudo systemctl enable --now campusiq`.
10. Check `curl --fail http://127.0.0.1:8080/actuator/health` and `sudo journalctl -u campusiq`. On the first start of an empty database, the bootstrap credentials create one administrator. Once verified, remove `BOOTSTRAP_ADMIN_PASSWORD` from the environment file and restart. Subsequent starts do not overwrite accounts.

For stricter separation, run migrations as a deployment stage and start the application with `SPRING_FLYWAY_ENABLED=false`. Hibernate still validates the schema. Do not disable Flyway before migrations have been applied.

## DNS and browser HTTPS

Point a hostname you control at the stack's Elastic IP. Obtain a valid certificate through your institution's certificate process or ACME tooling. If using the webroot challenge, temporarily serve `/.well-known/acme-challenge/` from `/var/www/html` on port 80 before installing the HTTPS configuration; the certificate files must exist before Nginx loads the final configuration.

Render the template without expanding Nginx's own `$host` and `$remote_addr` variables:

```bash
export DOMAIN=campus.your-institution.example
envsubst '${DOMAIN}' < deploy/nginx.conf > /tmp/campusiq-nginx.conf
sudo install -m 0644 /tmp/campusiq-nginx.conf /etc/nginx/conf.d/campusiq.conf
sudo nginx -t
sudo systemctl enable --now nginx
sudo systemctl reload nginx
```

Ensure the distribution's default server does not conflict with your hostname. Configure certificate renewal and reload Nginx after renewal. Test the public HTTPS hostname, the HTTP redirect, login, and a role-boundary rejection. Only localhost proxy addresses are trusted for forwarded headers. If adding an ALB, explicitly redesign trusted proxies and network rules.

## Operations and rollback

* Keep an immutable copy of the previously deployed JAR and its SHA-256. Replace the JAR atomically, restart systemd, and verify health before allowing traffic. Roll back the application artifact only if it is compatible with the current schema.
* Database changes need additive, forward-compatible migrations. A failed MySQL DDL migration can leave partial schema changes because DDL is not fully transactional. Inspect and repair deliberately; never auto-delete production tables to retry.
* Before risky migrations, take a manual RDS snapshot. Periodically restore a backup to a separate instance and verify the app against it. A backup that has never been restored is not a verified recovery plan.
* Use CloudWatch or your monitoring platform for EC2 memory/disk, CPU, systemd restarts, RDS connections/storage, login failure bursts, HTTP errors and latency. The supplied service exports only a minimal health endpoint; dashboard alert integration is not implemented.
* Rotate database credentials, the JWT secret and bootstrap credentials through an operator-controlled workflow. Rotating the JWT secret revokes all current sessions. Refresh the RDS CA bundle ahead of certificate rotation.
* Scaling beyond one instance requires a shared login limiter, an ALB, operational monitoring and load testing. Consider Multi-AZ RDS and multiple application instances for availability. The current template has neither.

Official references: [RDS connection security](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/securing-mysql-connections.html), [requiring TLS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/mysql-ssl-connections.require-ssl.html), [JDBC certificate verification](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/ssl-certificate-rotation-mysql.html), and [Corretto installation](https://docs.aws.amazon.com/corretto/latest/corretto-21-ug/amazon-linux-install.html).

## Railway hosting preparation

`railway.json` selects `deploy/Dockerfile` with the repository root as the build context and `/actuator/health` as the readiness check. The application already reads Railway's `PORT`. The full Spring Boot application serves both the frontend and API.

Deployment is not yet created. Connect an authorized Railway workspace, inspect its plan and available credits, then provision the app and a private MySQL service with persistent storage. Use the provider's current database settings to construct a JDBC URL; `MYSQL_URL` is not a JDBC URL. Configure verified database transport rather than disabling TLS to get past a connection error.

Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, a newly generated `JWT_SECRET`, `BOOTSTRAP_ADMIN_EMAIL`, and a unique `BOOTSTRAP_ADMIN_PASSWORD` using service variables, never committed files. Leave `SPRING_PROFILES_ACTIVE` unset: the existing `demo` profile has public development credentials and an ephemeral database. Remove the bootstrap password after creating the first administrator.

For an interview showcase with fictional data, `APP_ALLOW_DEMO_MODEL=true` explicitly enables the existing synthetic model without enabling demo accounts; the interface continues to label its output. Leave it disabled for real student data until a suitable model is validated. Create fictional users and course records through the authenticated APIs after deployment.

Generate a public HTTPS application domain only after successful startup. Keep MySQL private. Verify health, sign-in, an academic workflow and the AI coach through that URL before presenting it as live. Trial credits, plan limits and account status affect ongoing availability; no always-free or permanent-uptime claim is made.

Official references: https://docs.railway.com/config-as-code , https://docs.railway.com/databases/mysql , https://docs.railway.com/cli/deploying .
