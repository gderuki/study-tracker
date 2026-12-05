CREATE TABLE study_checklist_item (
    id BIGINT PRIMARY KEY,
    topic_id BIGINT NOT NULL REFERENCES study_topic(id),
    parent_id BIGINT REFERENCES study_checklist_item(id),
    title TEXT NOT NULL,
    optional BOOLEAN NOT NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX ix_checklist_topic ON study_checklist_item(topic_id);

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Programming Paradigms', 'Computing Science', 'OOP; Functional paradigm; Declarative/Imperative approach', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 1, id, null, 'OOP', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 2, id, 1, 'Encapsulation', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 3, id, 1, 'Inheritance', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 4, id, 3, 'Types (class-based, prototype-based)', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 5, id, 3, 'Inheritance vs Composition', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 6, id, 3, 'Multiple Inheritance', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 7, id, 1, 'Abstraction', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 8, id, 1, 'Polymorphism', false FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 9, id, null, 'Functional paradigm', true FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 10, id, 9, 'Pure functions', true FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 11, id, 9, 'Recursion', true FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 12, id, 9, 'Higher-order functions', true FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 13, id, 9, 'Lazy evaluation', true FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 14, id, null, 'Declarative/Imperative approach', true FROM study_topic WHERE title = 'Programming Paradigms' AND category = 'Computing Science';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Data structures/Algorithms', 'Computing Science', 'Basic data structures (Array, Sets, Linked list, Stack, Queue, Maps); Trees basics; Language-specific collection API; Big O notation', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Data structures/Algorithms' AND category = 'Computing Science');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Data structures/Algorithms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 15, id, null, 'Basic data structures (Array, Sets, Linked list, Stack, Queue, Maps)', false FROM study_topic WHERE title = 'Data structures/Algorithms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 16, id, null, 'Trees basics', false FROM study_topic WHERE title = 'Data structures/Algorithms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 17, id, null, 'Language-specific collection API', false FROM study_topic WHERE title = 'Data structures/Algorithms' AND category = 'Computing Science';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 18, id, null, 'Big O notation', false FROM study_topic WHERE title = 'Data structures/Algorithms' AND category = 'Computing Science';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Microservices', 'Architecture & Design', 'Microservices use cases, pros/cons; Microservices vs monolithic architecture or SOA; Saga pattern; Observability (covered by Observability section)', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Microservices' AND category = 'Architecture & Design');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Microservices' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 19, id, null, 'Microservices use cases, pros/cons', false FROM study_topic WHERE title = 'Microservices' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 20, id, null, 'Microservices vs monolithic architecture or SOA', false FROM study_topic WHERE title = 'Microservices' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 21, id, null, 'Saga pattern', false FROM study_topic WHERE title = 'Microservices' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 22, id, null, 'Observability (covered by Observability section)', false FROM study_topic WHERE title = 'Microservices' AND category = 'Architecture & Design';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Security', 'Architecture & Design', 'Authentication vs Authorization; Types of authentication (passwords, tokens, certificates); RBAC vs ABAC; Working principles of OAuth 2.0; OWASP Top Ten', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Security' AND category = 'Architecture & Design');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Security' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 23, id, null, 'Authentication vs Authorization', false FROM study_topic WHERE title = 'Security' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 24, id, null, 'Types of authentication (passwords, tokens, certificates)', false FROM study_topic WHERE title = 'Security' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 25, id, null, 'RBAC vs ABAC', false FROM study_topic WHERE title = 'Security' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 26, id, null, 'Working principles of OAuth 2.0', false FROM study_topic WHERE title = 'Security' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 27, id, null, 'OWASP Top Ten', false FROM study_topic WHERE title = 'Security' AND category = 'Architecture & Design';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Integration', 'Architecture & Design', 'API; API design; Web Security; Reliability; Messaging; GraphQL; WebSockets', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 28, id, null, 'API', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 29, id, 28, 'REST', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 30, id, 29, 'Concept', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 31, id, 29, 'URL Structure', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 32, id, 29, 'HTTP Methods', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 33, id, 29, 'HTTP Statuses', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 34, id, 29, 'HTTP Headers', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 35, id, 29, 'Versioning', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 36, id, 28, 'RPC', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 37, id, null, 'API design', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 38, id, 37, 'Sync vs Async', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 39, id, null, 'Web Security', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 40, id, 39, 'CORS', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 41, id, 39, 'CSRF', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 42, id, 39, 'HTTP method properties (safe / idempotent)', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 43, id, 39, 'Cookies', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 44, id, null, 'Reliability', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 45, id, 44, 'Cacheable', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 46, id, 44, 'Circuit Breaker', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 47, id, 44, 'Retrying calls', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 48, id, 44, 'Data integrity', false FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 49, id, null, 'Messaging', true FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 50, id, 49, 'Queues and Topics', true FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 51, id, 49, 'Messages and Events', true FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 52, id, null, 'GraphQL', true FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 53, id, null, 'WebSockets', true FROM study_topic WHERE title = 'Integration' AND category = 'Architecture & Design';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'ORM', 'Implementation', 'ORM pros/cons, use cases; Association mapping; Performance tuning (fetch types, native queries, N+1 select problem, fetch size, scrolling, stateless sessions, batch inserts/updates); Caching (multi-node setup, 1st vs 2nd level caching)', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'ORM' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'ORM' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 54, id, null, 'ORM pros/cons, use cases', false FROM study_topic WHERE title = 'ORM' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 55, id, null, 'Association mapping', false FROM study_topic WHERE title = 'ORM' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 56, id, null, 'Performance tuning (fetch types, native queries, N+1 select problem, fetch size, scrolling, stateless sessions, batch inserts/updates)', false FROM study_topic WHERE title = 'ORM' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 57, id, null, 'Caching (multi-node setup, 1st vs 2nd level caching)', false FROM study_topic WHERE title = 'ORM' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Language-specific frameworks', 'Implementation', 'DI, IoC; Web; Security', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Language-specific frameworks' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Language-specific frameworks' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 58, id, null, 'DI, IoC', false FROM study_topic WHERE title = 'Language-specific frameworks' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 59, id, null, 'Web', false FROM study_topic WHERE title = 'Language-specific frameworks' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 60, id, null, 'Security', false FROM study_topic WHERE title = 'Language-specific frameworks' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Code Quality', 'Implementation', 'What is clean code? (topic for discussion); SOLID; Library design, modularization and packaging; Legacy-spaghetti code refactoring best practices; Code quality tooling; Technical debt: reasons and how to handle it; Decomposition; Code Comments; Components coupling and cohesion; DRY, KISS, YAGNI, RTFM', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 61, id, null, 'What is clean code? (topic for discussion)', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 62, id, null, 'SOLID', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 63, id, null, 'Library design, modularization and packaging', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 64, id, null, 'Legacy-spaghetti code refactoring best practices', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 65, id, null, 'Code quality tooling', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 66, id, null, 'Technical debt: reasons and how to handle it', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 67, id, null, 'Decomposition', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 68, id, null, 'Code Comments', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 69, id, null, 'Components coupling and cohesion', false FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 70, id, null, 'DRY, KISS, YAGNI, RTFM', true FROM study_topic WHERE title = 'Code Quality' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Design Patterns (GoF)', 'Implementation', 'Creational: Builder, Factory Method, Singleton; Structural: Adapter, Composite, Decorator, Proxy; Behavioural: Chain of Responsibility, Command, Observer, Visitor, Strategy', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Design Patterns (GoF)' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Design Patterns (GoF)' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 71, id, null, 'Creational: Builder, Factory Method, Singleton', false FROM study_topic WHERE title = 'Design Patterns (GoF)' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 72, id, null, 'Structural: Adapter, Composite, Decorator, Proxy', true FROM study_topic WHERE title = 'Design Patterns (GoF)' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 73, id, null, 'Behavioural: Chain of Responsibility, Command, Observer, Visitor, Strategy', true FROM study_topic WHERE title = 'Design Patterns (GoF)' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Concurrent Programming', 'Implementation', 'Problems and solving (mutable state, atomicity, deadlocks, synchronization, race conditions); Parallel vs Concurrent; Async vs Sync; Process vs Thread; Node.js (only for Node.js developers)', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 74, id, null, 'Problems and solving (mutable state, atomicity, deadlocks, synchronization, race conditions)', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 75, id, null, 'Parallel vs Concurrent', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 76, id, null, 'Async vs Sync', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 77, id, null, 'Process vs Thread', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 78, id, null, 'Node.js (only for Node.js developers)', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 79, id, 78, 'Data sharing in async processes', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 80, id, 78, 'Event loop', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 81, id, 78, 'Async Patterns', false FROM study_topic WHERE title = 'Concurrent Programming' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Functional Testing', 'Implementation', 'Unit testing (frameworks, approaches); Mocking and Stubbing; Integration testing', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Functional Testing' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Functional Testing' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 82, id, null, 'Unit testing (frameworks, approaches)', false FROM study_topic WHERE title = 'Functional Testing' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 83, id, null, 'Mocking and Stubbing', false FROM study_topic WHERE title = 'Functional Testing' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 84, id, null, 'Integration testing', false FROM study_topic WHERE title = 'Functional Testing' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Dev Tooling', 'Implementation', 'Build tools; Profiling; Language tool-chain; Git; DB versioning tools', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 85, id, null, 'Build tools', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 86, id, 85, 'Dependencies (transitive dependencies, dependency conflicts/exclusions)', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 87, id, null, 'Profiling', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 88, id, null, 'Language tool-chain', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 89, id, null, 'Git', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 90, id, 89, 'Branching concept', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 91, id, 89, 'Merging strategies', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 92, id, 89, 'Rebasing', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 93, id, null, 'DB versioning tools', false FROM study_topic WHERE title = 'Dev Tooling' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Performance', 'Implementation', 'Common issues / Root causes of performance problems', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Performance' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Performance' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 94, id, null, 'Common issues / Root causes of performance problems', false FROM study_topic WHERE title = 'Performance' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Programming language specifics', 'Implementation', 'New features (relevant language); Kotlin vs Java', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Programming language specifics' AND category = 'Implementation');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Programming language specifics' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 95, id, null, 'New features (relevant language)', false FROM study_topic WHERE title = 'Programming language specifics' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 96, id, 95, 'Java 8+', false FROM study_topic WHERE title = 'Programming language specifics' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 97, id, 95, '.NET 6 + C# 10', false FROM study_topic WHERE title = 'Programming language specifics' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 98, id, 95, 'JS (ECMA 2015+)', false FROM study_topic WHERE title = 'Programming language specifics' AND category = 'Implementation';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 99, id, null, 'Kotlin vs Java', true FROM study_topic WHERE title = 'Programming language specifics' AND category = 'Implementation';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Runtime/VM', 'Infrastructure', 'VM, cons and pros; Heap and stack; Garbage collection', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Runtime/VM' AND category = 'Infrastructure');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Runtime/VM' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 100, id, null, 'VM, cons and pros', false FROM study_topic WHERE title = 'Runtime/VM' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 101, id, null, 'Heap and stack', false FROM study_topic WHERE title = 'Runtime/VM' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 102, id, null, 'Garbage collection', false FROM study_topic WHERE title = 'Runtime/VM' AND category = 'Infrastructure';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'RDBMS', 'Infrastructure', 'SQL; ACID; Isolation levels; Data modelling', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 103, id, null, 'SQL', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 104, id, 103, 'Joins', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 105, id, 103, 'Constraints', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 106, id, 103, 'Indexes', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 107, id, null, 'ACID', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 108, id, null, 'Isolation levels', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 109, id, null, 'Data modelling', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 110, id, 109, 'Logical data modelling', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 111, id, 109, 'Physical data modelling', false FROM study_topic WHERE title = 'RDBMS' AND category = 'Infrastructure';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'NoSQL', 'Infrastructure', 'Types of NoSQL DB data storage; BASE; Main differences between SQL and NoSQL DBs; Problems, use cases, classification', true
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'NoSQL' AND category = 'Infrastructure');
UPDATE study_topic SET is_nice_to_have = true WHERE title = 'NoSQL' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 112, id, null, 'Types of NoSQL DB data storage', true FROM study_topic WHERE title = 'NoSQL' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 113, id, null, 'BASE', true FROM study_topic WHERE title = 'NoSQL' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 114, id, null, 'Main differences between SQL and NoSQL DBs', true FROM study_topic WHERE title = 'NoSQL' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 115, id, null, 'Problems, use cases, classification', true FROM study_topic WHERE title = 'NoSQL' AND category = 'Infrastructure';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Cloud Computing', 'Infrastructure', 'Deployment models with real examples (source terminology); Service models (source terminology)', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 116, id, null, 'Deployment models with real examples (source terminology)', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 117, id, 116, 'Infrastructure as a Service', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 118, id, 116, 'Platform as a Service', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 119, id, 116, 'Software as a Service', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 120, id, 116, 'Database as a Service', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 121, id, null, 'Service models (source terminology)', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 122, id, 121, 'Public Cloud', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 123, id, 121, 'Private Cloud', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 124, id, 121, 'Hybrid Cloud', false FROM study_topic WHERE title = 'Cloud Computing' AND category = 'Infrastructure';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Fundamentals', 'DevSecOps', 'Cultural aspects; Operational Excellence Principles', true
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Fundamentals' AND category = 'DevSecOps');
UPDATE study_topic SET is_nice_to_have = true WHERE title = 'Fundamentals' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 125, id, null, 'Cultural aspects', true FROM study_topic WHERE title = 'Fundamentals' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 126, id, null, 'Operational Excellence Principles', true FROM study_topic WHERE title = 'Fundamentals' AND category = 'DevSecOps';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Agile', 'DevSecOps', 'Agile Manifesto; How the 12 principles in the Agile Manifesto work in real life; Principles & Ceremonies; Scrum, Kanban', true
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Agile' AND category = 'DevSecOps');
UPDATE study_topic SET is_nice_to_have = true WHERE title = 'Agile' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 127, id, null, 'Agile Manifesto', true FROM study_topic WHERE title = 'Agile' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 128, id, null, 'How the 12 principles in the Agile Manifesto work in real life', true FROM study_topic WHERE title = 'Agile' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 129, id, null, 'Principles & Ceremonies', true FROM study_topic WHERE title = 'Agile' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 130, id, null, 'Scrum, Kanban', true FROM study_topic WHERE title = 'Agile' AND category = 'DevSecOps';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'CI/CD Pipelines', 'DevSecOps', 'Continuous integration; Continuous delivery; Continuous deployment; Typical Pipeline stages; YAML vs Manual pipelines; Typical Pipelines types (Build, Release etc.); SAST', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 131, id, null, 'Continuous integration', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 132, id, null, 'Continuous delivery', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 133, id, null, 'Continuous deployment', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 134, id, null, 'Typical Pipeline stages', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 135, id, null, 'YAML vs Manual pipelines', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 136, id, null, 'Typical Pipelines types (Build, Release etc.)', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 137, id, null, 'SAST', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 138, id, 137, 'Code analysis tools', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 139, id, 137, 'Vulnerabilities check', false FROM study_topic WHERE title = 'CI/CD Pipelines' AND category = 'DevSecOps';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Containerization', 'DevSecOps', 'Container Management; Container Orchestration', true
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Containerization' AND category = 'DevSecOps');
UPDATE study_topic SET is_nice_to_have = true WHERE title = 'Containerization' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 140, id, null, 'Container Management', true FROM study_topic WHERE title = 'Containerization' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 141, id, 140, 'Docker, Docker Compose', true FROM study_topic WHERE title = 'Containerization' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 142, id, null, 'Container Orchestration', true FROM study_topic WHERE title = 'Containerization' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 143, id, 142, 'K8s Operation', true FROM study_topic WHERE title = 'Containerization' AND category = 'DevSecOps';

INSERT INTO study_topic (title, category, description, is_nice_to_have)
SELECT 'Observability', 'DevSecOps', 'Logging; Distributed tracing; Alerting; Metrics', false
WHERE NOT EXISTS (SELECT 1 FROM study_topic WHERE title = 'Observability' AND category = 'DevSecOps');
UPDATE study_topic SET is_nice_to_have = false WHERE title = 'Observability' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 144, id, null, 'Logging', false FROM study_topic WHERE title = 'Observability' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 145, id, null, 'Distributed tracing', false FROM study_topic WHERE title = 'Observability' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 146, id, null, 'Alerting', false FROM study_topic WHERE title = 'Observability' AND category = 'DevSecOps';
INSERT INTO study_checklist_item (id, topic_id, parent_id, title, optional)
SELECT 147, id, null, 'Metrics', false FROM study_topic WHERE title = 'Observability' AND category = 'DevSecOps';
