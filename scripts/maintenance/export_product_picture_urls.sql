set markup csv on
set feedback off
set pagesize 0
set trimspool on
set heading on
spool product_picture_urls.csv
select id, picture_saved_location
from product_pictures
where picture_saved_location like 'http://%'
   or picture_saved_location like 'https://%'
order by id;
spool off
exit
