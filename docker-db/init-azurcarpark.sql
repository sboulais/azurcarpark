CREATE DATABASE azurcarpark;
CREATE USER 'azurcarpark'@'%' IDENTIFIED BY 'azurcarpark';
GRANT ALL PRIVILEGES ON azurcarpark.* TO 'azurcarpark'@'%';

