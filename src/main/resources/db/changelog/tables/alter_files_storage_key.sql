-- содержимое файлов переносится из БД на диск: вместо file_content появляется ключ storage_key
alter table files add column storage_key varchar(64);

update files set storage_key = 'legacy_' || id where storage_key is null;

alter table files alter column storage_key set not null;

alter table files drop column file_content;
