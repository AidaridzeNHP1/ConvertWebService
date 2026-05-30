# PDF Converter Service

Отдельный Python microservice для конвертации `PDF -> DOCX`.

- `pdf2docx` используется для PDF с текстовым слоем.
- Tesseract OCR используется для сканированных PDF.

## Установка

```powershell
cd pdf-converter-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
```

Для OCR нужно отдельно установить Tesseract OCR и языковые пакеты `rus` и `eng`.
По умолчанию сервис ищет Tesseract здесь:

```text
C:/Aidar/Tesseract/tesseract.exe
```

Если Tesseract установлен в другом месте, укажи путь через переменную окружения:

```powershell
$env:TESSERACT_PATH = "C:/Aidar/Tesseract/tesseract.exe"
```

## Запуск

```powershell
cd pdf-converter-service
.\.venv\Scripts\Activate.ps1
python -m uvicorn app.main:app --host 127.0.0.1 --port 8090
```

Проверка:

```powershell
Invoke-RestMethod http://127.0.0.1:8090/health
```

## Endpoints

`POST /convert/pdf-to-docx`

Multipart form поле:

- `file` - PDF-файл.

`POST /convert/scanned-pdf-to-docx`

Multipart form поля:

- `file` - PDF-файл.
- `language` - языки OCR, по умолчанию `rus+eng`.
- `dpi` - качество рендера страниц для OCR, по умолчанию `220`.
