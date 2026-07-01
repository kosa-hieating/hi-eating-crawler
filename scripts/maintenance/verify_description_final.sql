set linesize 320
set pagesize 80
set feedback off
column sample_text format a180
column img_sample format a220

select count(*) as section_description_count
from products
where dbms_lob.instr(description, '<section', 1, 1) > 0;

select count(*) as remaining_relative_src_count
from products
where dbms_lob.instr(description, 'src="/', 1, 1) > 0
   or dbms_lob.instr(description, 'src=''/', 1, 1) > 0;

select count(*) as absolute_greating_src_count
from products
where dbms_lob.instr(description, 'src="https://www.greating.co.kr/', 1, 1) > 0
   or dbms_lob.instr(description, 'src=''https://www.greating.co.kr/', 1, 1) > 0;

select dbms_lob.substr(description, 180, greatest(1, dbms_lob.instr(description, 'detail_packaging.jpg', 1, 1) - 80)) as sample_text
from products
where id = 1;

select dbms_lob.substr(description, 220, greatest(1, dbms_lob.instr(description, 'src="https://www.greating.co.kr/', 1, 1) - 40)) as img_sample
from products
where id = 1;
exit
