# Maintenance scripts

This directory contains one-off maintenance scripts used to normalize already-crawled Greating product data in Oracle.

The main crawler currently stores product descriptions from the category list API. These scripts re-read the current database rows, resolve each product detail page, extract detail HTML sections, and update `products.description` with the detail page HTML.

## Prerequisites

- Windows PowerShell
- Oracle SQL*Plus
- Oracle connection for the target schema
- Network access to `https://www.greating.co.kr`

Run commands from this directory:

```powershell
cd scripts\maintenance
```

For Korean text, run SQL*Plus with UTF-8 client encoding:

```powershell
$env:NLS_LANG = 'KOREAN_KOREA.AL32UTF8'
```

## Update product descriptions

1. Export products from Oracle:

```powershell
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @export_products_for_description.sql
```

This creates `products_for_description.csv`.

2. Crawl detail pages and generate update SQL:

```powershell
powershell.exe -ExecutionPolicy Bypass -File .\build_product_description_updates.ps1
```

This creates:

- `update_product_descriptions.sql`
- `product_description_missing.csv` when some rows cannot be fully resolved

The generated SQL writes CLOB values with `DBMS_LOB.WRITEAPPEND`.

3. Apply generated description updates:

```powershell
$env:NLS_LANG = 'KOREAN_KOREA.AL32UTF8'
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @update_product_descriptions.sql
```

4. Normalize any remaining relative image `src` values:

```powershell
$env:NLS_LANG = 'KOREAN_KOREA.AL32UTF8'
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @fix_relative_img_src_in_descriptions.sql
```

5. Verify final state:

```powershell
$env:NLS_LANG = 'KOREAN_KOREA.AL32UTF8'
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @verify_description_final.sql
```

Expected checks:

- `SECTION_DESCRIPTION_COUNT` should match the number of rows successfully updated.
- `REMAINING_RELATIVE_SRC_COUNT` should be `0`.
- `ABSOLUTE_GREATING_SRC_COUNT` should match the number of updated rows.

## Download product images

These scripts download external `product_pictures.picture_saved_location` URLs and rewrite them to local Nginx-served URIs.

1. Export external image URLs:

```powershell
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @export_product_picture_urls.sql
```

2. Download images and generate update SQL:

```powershell
powershell.exe -ExecutionPolicy Bypass -File .\download_product_pictures.ps1
```

The script downloads images to:

```text
C:\hieating-files\uploads\products
```

It creates `update_product_picture_uris.sql`.

3. Apply picture URI updates:

```powershell
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @update_product_picture_uris.sql
```

4. Verify:

```powershell
sqlplus -L -S project2/0000@localhost:1521/xepdb1 @verify_product_picture_uris.sql
```

## Generated files

Do not commit generated outputs:

- `products_for_description.csv`
- `product_description_missing.csv`
- `update_product_descriptions.sql`
- `product_picture_urls.csv`
- `product_picture_download_failures.csv`
- `update_product_picture_uris.sql`
