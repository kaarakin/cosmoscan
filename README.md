# КосмоСкан 

Информационная система для автоматической технической проверки контрольных работ студентов.

---

## Быстрый старт

### Требования
- Docker Desktop (или Docker Engine + Compose plugin)
- Порты 8080, 8081, 8082, 5432 должны быть свободны

### Запуск одной командой

```bash
git clone <repo-url>
cd kosmoskan
docker compose up --build
```

| Сервис | URL |
|--------|-----|
| **API Gateway** | http://localhost:8080/api/health |
| Gateway Swagger | http://localhost:8080/swagger-ui.html |
| File Storing Swagger | http://localhost:8081/swagger-ui.html |
| File Analysis Swagger | http://localhost:8082/swagger-ui.html |

### Быстрая проверка через curl

```bash
# 1. Загрузить работу (замените path/to/file.pdf своим файлом)
curl -X POST http://localhost:8080/api/works \
  -F "studentName=Иванов Иван Иванович" \
  -F "file=@/path/to/essay.pdf"

# 2. Получить все работы
curl http://localhost:8080/api/works

# 3. Получить отчёты по работе с id=1
curl http://localhost:8080/api/works/1/reports

# 4. Просмотр дашборда преподавателя (все отчёты)
curl http://localhost:8080/api/reports

# 5. Облако слов (PNG-изображение)
curl http://localhost:8082/api/wordcloud/1 --output wordcloud.png
```

---

## Описание микросервисов

### 1. API Gateway (`:8080`)
Центральный посредник. Принимает **все** запросы от клиентов.

**Ключевая логика** при загрузке работы (`POST /api/works`):
1. Пересылает файл в **File Storing Service** — файл сохраняется на диске и в БД.
2. Немедленно вызывает **File Analysis Service** — запускает анализ.
3. Возвращает клиенту **единый ответ**, содержащий и метаданные работы, и отчёт.

**Устойчивость к сбоям**: если Analysis Service недоступен, Gateway всё равно возвращает `201 Created` с пометкой в поле `report`, что анализ будет выполнен позже. Работа при этом уже сохранена.

### 2. File Storing Service (`:8081`)
Отвечает **только** за хранение и выдачу файлов.

- Сохраняет файлы в volume `/app/uploads` с UUID-префиксом в имени (избегает коллизий).
- Хранит метаданные в таблице `works`.
- Предоставляет endpoint `PATCH /api/works/{id}/status` — вызывается Analysis Service после проверки.

### 3. File Analysis Service (`:8082`)
Отвечает **только** за анализ и хранение отчётов.

Итоговый статус:
- `ACCEPTED` — оба критерия выполнены
- `NEEDS_REVISION` — хотя бы один нарушен

**Облако слов** генерируется библиотекой **Kumo** для файлов pdf/docx/txt. Сохраняется в `/app/reports/wordcloud_{workId}.png`. Доступно через `GET /api/wordcloud/{workId}`.

---

## API Reference

### Gateway API (`localhost:8080`)

| Метод | Путь | Описание |
|-------|------|----------|
| `POST` | `/api/works` | Загрузить работу + запустить анализ |
| `GET` | `/api/works` | Список всех работ |
| `GET` | `/api/works?studentName=X` | Поиск по ФИО студента |
| `GET` | `/api/works/{id}` | Метаданные работы по ID |
| `GET` | `/api/works/{id}/reports` | Все отчёты по работе |
| `GET` | `/api/works/{id}/reports/latest` | Последний отчёт по работе |
| `GET` | `/api/reports` | Все отчёты (дашборд преподавателя) |
| `GET` | `/api/health` | Агрегированный health-статус |

### File Storing Service (`localhost:8081`)

| Метод | Путь | Описание |
|-------|------|----------|
| `POST` | `/api/works` | Загрузить файл |
| `GET` | `/api/works` | Список работ |
| `GET` | `/api/works/{id}` | Метаданные |
| `GET` | `/api/works/{id}/download` | Скачать файл |
| `PATCH` | `/api/works/{id}/status` | Обновить статус (внутренний) |
| `DELETE` | `/api/works/{id}` | Удалить работу |

### File Analysis Service (`localhost:8082`)

| Метод | Путь | Описание |
|-------|------|----------|
| `POST` | `/api/analyse` | Запустить анализ (внутренний) |
| `GET` | `/api/works/{id}/reports` | Отчёты по работе |
| `GET` | `/api/works/{id}/reports/latest` | Последний отчёт |
| `GET` | `/api/reports` | Все отчёты |
| `GET` | `/api/wordcloud/{workId}` | PNG облако слов |

---

## Тестирование

### Запуск тестов

```bash
# File Storing Service
cd file-storing-service
mvn test

# File Analysis Service
cd file-analysis-service
mvn test

# Покрытие (JaCoCo HTML report)
mvn verify
# Отчёт: target/site/jacoco/index.html
```
