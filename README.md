# ConvertWebService

Сервис конвертации документов с авторизацией пользователей, историей конвертаций, Java backend, Vue frontend и отдельным Python-сервисом для PDF -> DOCX/OCR.

## Структура проекта

- `backend` - Spring Boot API, авторизация, история, хранение файлов, интеграция с LibreOffice и PDF-сервисом.
- `frontend` - Vue/Vite клиентское приложение.
- `pdf-converter-service` - FastAPI microservice для `pdf2docx` и Tesseract OCR.
- `docker-compose.yml` - запуск всего приложения одной командой.

## Запуск через Docker

Требования:

- Docker Desktop с WSL2 backend.
- Свободные порты `5173`, `8080`, `8090`, `3307`.

Первый запуск:

```powershell
copy .env.example .env
docker compose up --build
```

После запуска:

- frontend: `http://localhost:5173`
- backend API: `http://localhost:8080/api`
- conversion engine status: `http://localhost:8080/api/public/conversion-engine`
- Python PDF service health: `http://localhost:8090/health`
- MySQL доступен с хоста на порту `3307`

Остановить контейнеры:

```powershell
docker compose down
```

Остановить контейнеры и удалить локальные Docker-данные БД/загрузок:

```powershell
docker compose down -v
```

## Локальный запуск без Docker

Для локального запуска нужны:

- MySQL/MariaDB, например через XAMPP.
- LibreOffice.
- Python-сервис `pdf-converter-service`, если нужна PDF -> DOCX/OCR конвертация.

Backend:

```powershell
cd backend
mvn spring-boot:run
```

Frontend:

```powershell
cd frontend
npm run dev
```

Python PDF service:

```powershell
cd pdf-converter-service
.\.venv\Scripts\Activate.ps1
python -m uvicorn app.main:app --host 127.0.0.1 --port 8090
```

## Сборка без Docker

```powershell
cd backend
mvn -DskipTests package
```

```powershell
cd frontend
npm run build
```
