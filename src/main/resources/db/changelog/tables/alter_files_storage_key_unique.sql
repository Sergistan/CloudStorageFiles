-- ключ storage_key указывает на конкретный файл на диске, поэтому обязан быть уникальным
alter table files add constraint files_storage_key_key unique (storage_key);
