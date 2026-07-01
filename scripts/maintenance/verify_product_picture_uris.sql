set linesize 240
set pagesize 50
set feedback off
column picture_saved_location format a120
select count(*) as total_rows from product_pictures;
select count(*) as http_url_rows
from product_pictures
where picture_saved_location like 'http://%'
   or picture_saved_location like 'https://%';
select count(*) as uri_rows
from product_pictures
where picture_saved_location like '/uploads/products/%';
select id, picture_saved_location
from product_pictures
where rownum <= 5
order by id;
exit
