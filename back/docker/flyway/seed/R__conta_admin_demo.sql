-- Conta de administrador para demonstracao, aplicada so pelo Flyway do Docker Compose (ambiente local).
--   E-mail: admin@teste.com
--   Senha:  123456 (a mesma do modo mock do app)
-- No banco fica apenas o hash BCrypt da senha. Nao aplique esta pasta em um servidor publico.
--
-- Migration repetivel e idempotente: cria a conta se ela nao existir; se o e-mail ja existir,
-- devolve o perfil ADMIN e a senha de demonstracao a essa conta.
MERGE INTO users u
USING (SELECT 'admin@teste.com' AS email FROM dual) demo
ON (u.email = demo.email)
WHEN MATCHED THEN UPDATE SET
    u.role = 'ADMIN',
    u.password_hash = '$2a$10$.qPHD5jMC24RvUsyMpRC.uwoUV6i3mO0FkLFpP5Eo2ZyzRB4/KiD2',
    u.updated_at = SYS_EXTRACT_UTC(SYSTIMESTAMP)
WHEN NOT MATCHED THEN INSERT (
    first_name, last_name, birth_date, document, email, password_hash, created_at, updated_at, role
) VALUES (
    'Admin',
    'Complexo',
    DATE '1990-01-15',
    '10000000001',
    'admin@teste.com',
    '$2a$10$.qPHD5jMC24RvUsyMpRC.uwoUV6i3mO0FkLFpP5Eo2ZyzRB4/KiD2',
    SYS_EXTRACT_UTC(SYSTIMESTAMP),
    SYS_EXTRACT_UTC(SYSTIMESTAMP),
    'ADMIN'
);
