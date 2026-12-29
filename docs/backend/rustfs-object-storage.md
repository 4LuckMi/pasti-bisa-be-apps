# RustFS Object Storage Runbook

The backend supports `LOCAL` and S3-compatible `S3` stored files at the same time. Existing database rows remain `LOCAL`; new writes follow `STORAGE_PROVIDER`.

## RustFS provisioning

Use the RustFS S3 API endpoint, not the web console URL. Create or reuse the `pastisiap-docs` bucket and reserve the `question-bank/` prefix for this backend.

The application credential needs only these actions within the isolated prefix:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": ["s3:ListBucket"],
      "Resource": ["arn:aws:s3:::pastisiap-docs"],
      "Condition": {"StringLike": {"s3:prefix": ["question-bank", "question-bank/*"]}}
    },
    {
      "Effect": "Allow",
      "Action": ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"],
      "Resource": ["arn:aws:s3:::pastisiap-docs/question-bank/*"]
    }
  ]
}
```

Do not grant access to unrelated prefixes such as `creds/` or `vpn/`. Keep the access key and secret key in the deployment secret store.

## Deploy 1: dual read, local write

Deploy the new binary and migration while retaining the shared local volume.

```dotenv
STORAGE_PROVIDER=LOCAL
STORAGE_S3_ENABLED=true
STORAGE_S3_ENDPOINT=https://rustfs-s3.example.internal
STORAGE_S3_BUCKET=pastisiap-docs
STORAGE_S3_REGION=us-east-1
STORAGE_S3_PREFIX=question-bank
STORAGE_S3_PATH_STYLE=true
STORAGE_S3_ACCESS_KEY=<secret-store-value>
STORAGE_S3_SECRET_KEY=<secret-store-value>
STORAGE_S3_CONNECT_TIMEOUT=PT5S
STORAGE_S3_REQUEST_TIMEOUT=PT30S
STORAGE_S3_MAX_ATTEMPTS=3
STORAGE_S3_HEALTH_ENABLED=false
```

Verify that the API and worker start, existing workbook/PDF imports can be processed, source downloads work, and existing question images are still delivered.

## Deploy 2: S3 write cutover

After staging validation, change only:

```dotenv
STORAGE_PROVIDER=S3
```

Restart both API and worker. Run these smoke checks:

1. Upload one XLSM/XLSX and one PDF; confirm the import reaches `READY`, `NEEDS_INPUT`, or a known validation failure.
2. Confirm `stored_file.storage_provider = 'S3'` and the object key begins with `question-bank/`.
3. Download the source and compare its SHA-256 with the uploaded file.
4. Verify staff image preview and student image authorization, including explanation-image restrictions.
5. Upload a duplicate and confirm no extra S3 object remains.
6. Restart the worker and process another import to verify credentials are present in both services.

Set `STORAGE_S3_HEALTH_ENABLED=true` only if deployment health policy should mark the service unhealthy during a RustFS outage. Leaving it disabled avoids restart loops; storage operations still expose failure metrics and bounded errors.

## Rollback

Keep the dual-provider binary and local volume during the rollback window. To stop new S3 writes, restore:

```dotenv
STORAGE_PROVIDER=LOCAL
```

Do not roll back to an older binary after any `S3` rows exist, because older code cannot resolve the provider column. Existing S3 rows remain readable by the dual-provider binary.

## Deferred migration

Copying historical local objects to RustFS and retiring the shared volume is a separate controlled operation. It must verify the stored SHA-256 and size before changing each row from `LOCAL` to `S3`, retain the local copy for the rollback window, and reconcile object count and total bytes before volume removal.
