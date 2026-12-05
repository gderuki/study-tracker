-- Personal priorities are separate from the original assessment checklist.
INSERT INTO study_topic (title, category, description, is_nice_to_have)
VALUES
    ('Java Core', 'Interview Focus',
     'Углублённая практика Java: контракты объектов, коллекции, generics, исключения, время, конкурентность и JVM.', FALSE),
    ('Stream API', 'Interview Focus',
     'Практика обработки учебных сессий: преобразования, агрегации, collectors, ленивость и parallel streams.', FALSE),
    ('Messaging & Brokers', 'Interview Focus',
     'Лабораторный трек: RabbitMQ, Kafka, повторная доставка, идемпотентность, DLQ и transactional outbox.', FALSE);

INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT tasks.id, topic.id, NULL, tasks.title, FALSE
FROM (VALUES
    (148, 'Java Core', 'equals/hashCode: написать ключ темы для HashMap; проверить равные ключи и последствия изменения ключа после вставки.'),
    (149, 'Java Core', 'Коллекции: реализовать выбор уникальных тем и очередь занятий через List, Set, Map и Queue; объяснить сложность основных операций.'),
    (150, 'Java Core', 'Generics и PECS: написать типобезопасный метод копирования коллекций с extends/super; объяснить type erasure.'),
    (151, 'Java Core', 'Неизменяемость: спроектировать snapshot занятия с record и защитной копией списка; проверить невозможность внешней мутации.'),
    (152, 'Java Core', 'Исключения: написать чтение файла с try-with-resources; проверить закрытие ресурса и suppressed exceptions.'),
    (153, 'Java Core', 'Время: внедрить Clock в расчёты занятия и написать детерминированные тесты границ времени и пауз.'),
    (154, 'Java Core', 'Конкурентность: воспроизвести потерю обновлений общего счётчика; исправить через synchronized и AtomicInteger, проверить многопоточным тестом.'),
    (155, 'Java Core', 'ExecutorService и CompletableFuture: параллельно собрать независимые отчёты; обработать ошибку, таймаут и завершение executor.'),
    (156, 'Java Core', 'JVM: записать JFR-профиль генерации большого отчёта; найти основные аллокации и объяснить heap, stack и работу GC на примере.'),
    (157, 'Java Core', 'Интервью: объяснить happens-before, volatile, контракт equals/hashCode и ограничения generics; показать свой код и результаты тестов.'),
    (158, 'Stream API', 'map/filter: выбрать завершённые занятия и преобразовать их в DTO; сравнить с реализацией обычным циклом.'),
    (159, 'Stream API', 'flatMap: развернуть занятия в общий поток этапов; получить уникальные типы этапов и объяснить отличие от map.'),
    (160, 'Stream API', 'Collectors.groupingBy: посчитать суммарное время по теме и по типу этапа; проверить результат на фиксированном наборе данных.'),
    (161, 'Stream API', 'toMap: построить индекс тем; воспроизвести дубликат ключа и задать осмысленную merge-функцию.'),
    (162, 'Stream API', 'reduce и primitive streams: вычислить общее время через mapToLong/sum и reduce; проверить identity и ассоциативность операции.'),
    (163, 'Stream API', 'Ленивость и short-circuit: написать тест с filter, limit, anyMatch; показать, какие элементы реально обрабатываются.'),
    (164, 'Stream API', 'Optional: обработать отсутствие активного занятия; продемонстрировать разницу orElse и orElseGet без get на пустом значении.'),
    (165, 'Stream API', 'Сортировка: получить top-5 тем по времени с устойчивым порядком при равенстве; проверить пустой набор и граничные случаи.'),
    (166, 'Stream API', 'parallelStream: воспроизвести ошибку общей изменяемой коллекции и исправить через collect; сравнить с последовательным вариантом на измерениях.'),
    (167, 'Stream API', 'Интервью: решить агрегацию сессий без подсказок; объяснить pipeline, промежуточные/терминальные операции и ограничения parallel streams.'),
    (168, 'Messaging & Brokers', 'RabbitMQ: поднять отдельный учебный брокер в Docker Compose; создать exchange, queue и binding, отправить и прочитать первое сообщение.'),
    (169, 'Messaging & Brokers', 'Producer/consumer: реализовать учебную публикацию SessionCompleted с eventId, sessionId и временем события; покрыть доставку интеграционным тестом.'),
    (170, 'Messaging & Brokers', 'Acknowledgements: остановить consumer до ack, перезапустить и наблюдать повторную доставку; объяснить at-most-once и at-least-once.'),
    (171, 'Messaging & Brokers', 'Идемпотентность: дважды доставить одно событие; обеспечить единственный эффект через уникальный eventId в БД и тест.'),
    (172, 'Messaging & Brokers', 'Retry и DLQ: смоделировать временную и постоянную ошибку, ограничить повторы, направить проблемное сообщение в dead-letter queue и повторить его обработку вручную.'),
    (173, 'Messaging & Brokers', 'Kafka: поднять отдельный учебный broker, создать topic; отправить события с ключом sessionId и прочитать их в consumer group.'),
    (174, 'Messaging & Brokers', 'Partitions и ordering: отправить события с одинаковыми и разными ключами; добавить второй consumer и наблюдать распределение partitions и rebalance.'),
    (175, 'Messaging & Brokers', 'Offsets и replay: изменить момент commit, воспроизвести повторную обработку после сбоя; перечитать историю с выбранного offset.'),
    (176, 'Messaging & Brokers', 'Transactional outbox: сохранить завершение занятия и outbox-запись в одной транзакции; проверить сбой публикации, последующую доставку и обработку дубликатов.'),
    (177, 'Messaging & Brokers', 'Интервью: по результатам лабораторных сравнить RabbitMQ и Kafka; объяснить гарантии доставки, порядок, backpressure, consumer lag и границы exactly-once.')
) AS tasks(id, topic_title, title)
JOIN study_topic topic ON topic.title = tasks.topic_title AND topic.category = 'Interview Focus';
