set markup csv on
set feedback off
set pagesize 0
set trimspool on
set heading on
spool products_for_description.csv
select p.id, c.name as category_name, p.name as product_name
from products p
join categories c on c.id = p.category_id
order by p.id;
spool off
exit
