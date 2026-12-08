-- filename must be unique per user, not globally
alter table files drop constraint if exists files_filename_key;

alter table files add constraint files_user_filename_key unique (user_id, filename);
