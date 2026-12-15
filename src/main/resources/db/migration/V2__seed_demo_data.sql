-- Вигадані демо-дані. id не вказуємо: їх видає сама БД.
INSERT INTO lessons (title, lesson_date) VALUES
    ('Основи маршрутизації', '2026-12-15'),
    ('Протокол SSH', '2026-12-17');

INSERT INTO cadets (full_name, group_number) VALUES
    ('Тестовий Курсант Перший', '231'),
    ('Тестовий Курсант Другий', '231'),
    ('Тестовий Курсант Третій', '232');

WITH q AS (
    INSERT INTO questions (lesson_id, text, type, points)
    SELECT id, 'На якому рівні моделі OSI працює маршрутизатор?', 'SINGLE', 3
    FROM lessons WHERE title = 'Основи маршрутизації'
    RETURNING id
)
INSERT INTO answer_options (question_id, text, is_correct)
SELECT q.id, o.text, o.is_correct
FROM q CROSS JOIN (VALUES
    ('Канальний', FALSE),
    ('Мережевий', TRUE),
    ('Транспортний', FALSE)
) AS o (text, is_correct);

WITH q AS (
    INSERT INTO questions (lesson_id, text, type, points)
    SELECT id, 'Які протоколи є протоколами динамічної маршрутизації?', 'MULTIPLE', 5
    FROM lessons WHERE title = 'Основи маршрутизації'
    RETURNING id
)
INSERT INTO answer_options (question_id, text, is_correct)
SELECT q.id, o.text, o.is_correct
FROM q CROSS JOIN (VALUES
    ('OSPF', TRUE),
    ('BGP', TRUE),
    ('DHCP', FALSE),
    ('DNS', FALSE)
) AS o (text, is_correct);

INSERT INTO questions (lesson_id, text, type, points, correct_text)
SELECT id, 'Яка команда Linux показує таблицю маршрутизації (пакет iproute2)?', 'TEXT', 2, 'ip route'
FROM lessons WHERE title = 'Основи маршрутизації';
