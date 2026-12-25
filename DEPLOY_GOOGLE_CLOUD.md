# Deploy lên Google Cloud Run

## 1. Chuẩn bị

- Tạo MySQL trên Cloud SQL và tạo database `aesthetics`.
- Tạo Cloudinary account, lấy `cloud name`, API key và API secret.
- Không commit file `.env`; cấu hình secret bằng Secret Manager hoặc biến môi trường của Cloud Run.

## 2. Build image

```bash
gcloud builds submit --tag REGION-docker.pkg.dev/PROJECT_ID/aesthetics/aesthetics:latest
```

## 3. Deploy

```bash
gcloud run deploy aesthetics \
  --image REGION-docker.pkg.dev/PROJECT_ID/aesthetics/aesthetics:latest \
  --region REGION \
  --allow-unauthenticated \
  --set-env-vars JPA_DDL_AUTO=validate,COOKIE_SECURE=true,ADMIN_SEED_ENABLED=true \
  --set-env-vars MYSQL_URL='jdbc:mysql://CLOUD_SQL_PRIVATE_IP:3306/aesthetics?serverTimezone=UTC&useSSL=true&requireSSL=true' \
  --set-env-vars MYSQL_USERNAME='...' \
  --set-env-vars MYSQL_PASSWORD='...' \
  --set-env-vars ADMIN_USERNAME='...' \
  --set-env-vars ADMIN_PASSWORD='...' \
  --set-env-vars JWT_SECRET='random-secret-at-least-32-characters' \
  --set-env-vars CORS_ALLOWED_ORIGINS='https://YOUR_DOMAIN' \
  --set-env-vars CLOUDINARY_CLOUD_NAME='...' \
  --set-env-vars CLOUDINARY_API_KEY='...' \
  --set-env-vars CLOUDINARY_API_SECRET='...'
```

For production, replace sensitive `--set-env-vars` values with Secret Manager references. The application listens on Cloud Run's `PORT` value and exposes `/actuator/health` for health checks.

## 4. Database schema

Run the first deployment with `JPA_DDL_AUTO=update` only if the database is empty, then switch back to `JPA_DDL_AUTO=validate`. For a production database, use versioned migrations (Flyway or Liquibase) instead of relying on Hibernate schema updates.
