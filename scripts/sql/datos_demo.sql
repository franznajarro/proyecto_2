-- Datos de demostración para pruebas y capturas del informe.
-- Uso: mysql -u root -p proyecto_2_db < scripts/sql/datos_demo.sql
-- Es repetible: no duplica códigos ni documentos. Las categorías base vienen de data.sql.

INSERT IGNORE INTO producto (id_categoria, codigo, nombre, precio, stock, stock_minimo, estado) VALUES
 ((SELECT id_categoria FROM categoria WHERE nombre='Calzado'),        'SKU-001', 'Zapatillas Running Trail',      120.00, 45, 10, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Calzado'),        'SKU-002', 'Zapatillas Fútbol Sala',         95.00, 18,  8, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Calzado'),        'SKU-003', 'Sandalias Deportivas',           39.90,  4,  6, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Ropa Deportiva'), 'SKU-004', 'Camiseta Compresión Térmica',    35.00, 80, 15, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Ropa Deportiva'), 'SKU-005', 'Short Entrenamiento',            29.90, 60, 15, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Ropa Deportiva'), 'SKU-006', 'Casaca Oficial Selección',      189.00,  0,  5, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Equipamiento'),   'SKU-007', 'Pelota de Fútbol N5',            45.00,120, 20, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Equipamiento'),   'SKU-008', 'Balón de Básquet Evolution',     59.90, 12,  8, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Equipamiento'),   'SKU-009', 'Raqueta de Tenis Speed Pro',    180.00,  3,  5, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Accesorios'),     'SKU-010', 'Mochila Hidratación Outdoor',    65.00, 28, 10, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Accesorios'),     'SKU-011', 'Botella Térmica 750 ml',         24.50, 55, 12, TRUE),
 ((SELECT id_categoria FROM categoria WHERE nombre='Accesorios'),     'SKU-012', 'Guantes de Arquero',             52.00,  7, 10, TRUE);

INSERT IGNORE INTO cliente (documento, nombres, telefono, correo) VALUES
 ('45871236', 'María Fernanda Quispe', '987654321', 'maria.quispe@correo.com'),
 ('70214589', 'Carlos Huamán Ríos',    '956123478', NULL),
 ('20601234567', 'Club Deportivo Los Andes S.A.C.', '066312345', 'compras@losandes.pe');
