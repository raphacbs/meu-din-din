-- Frontend envia comprovantes como data URL (base64); varchar(1024) não comporta.
alter table attachment_metadata alter column file_url type text;
