set define off
whenever sqlerror exit sql.sqlcode rollback

update products
set description = replace(
                    replace(
                      description,
                      'src="/',
                      'src="https://www.greating.co.kr/'
                    ),
                    'src=''/',
                    'src=''https://www.greating.co.kr/'
                  ),
    updated_at = systimestamp
where dbms_lob.instr(description, '<section', 1, 1) > 0
  and (
       dbms_lob.instr(description, 'src="/', 1, 1) > 0
    or dbms_lob.instr(description, 'src=''/', 1, 1) > 0
  );

commit;
exit
