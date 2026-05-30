FROM python:3.12-slim-bookworm
WORKDIR /app

RUN apt-get update -o Acquire::Retries=5 \
    && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends --fix-missing \
        tesseract-ocr \
        tesseract-ocr-eng \
        tesseract-ocr-rus \
        libgomp1 \
        libglib2.0-0 \
        libgl1 \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/*

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY app ./app

ENV TESSERACT_PATH=/usr/bin/tesseract
EXPOSE 8090
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8090"]
