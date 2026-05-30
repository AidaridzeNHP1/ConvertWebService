from pathlib import Path
import os
import shutil
import tempfile
from uuid import uuid4

import fitz
import pytesseract
from docx import Document
from fastapi import BackgroundTasks, FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import FileResponse
from pdf2docx import Converter
from PIL import Image


app = FastAPI(title="PDF Converter Service")
DEFAULT_TESSERACT_PATH = Path("C:/Aidar/Tesseract/tesseract.exe")


@app.get("/health")
def health():
    tesseract_path = find_tesseract()
    return {
        "status": "UP",
        "engine": "pdf2docx",
        "ocr": {
            "engine": "tesseract",
            "available": tesseract_path is not None,
            "path": str(tesseract_path) if tesseract_path else None,
        },
    }


@app.post("/convert/pdf-to-docx")
async def convert_pdf_to_docx(background_tasks: BackgroundTasks, file: UploadFile = File(...)):
    file_name = file.filename or "document.pdf"
    if not file_name.lower().endswith(".pdf"):
        raise HTTPException(status_code=400, detail="Only PDF files are supported")

    request_id = uuid4().hex
    work_dir = Path(tempfile.mkdtemp(prefix=f"pdf2docx-{request_id}-"))
    input_path = work_dir / "input.pdf"
    output_path = work_dir / "output.docx"

    try:
        content = await file.read()
        if not content:
            raise HTTPException(status_code=400, detail="Uploaded file is empty")
        input_path.write_bytes(content)

        converter = Converter(str(input_path))
        try:
            converter.convert(str(output_path))
        finally:
            converter.close()

        if not output_path.exists() or output_path.stat().st_size == 0:
            raise HTTPException(status_code=500, detail="pdf2docx did not create an output file")

        background_tasks.add_task(shutil.rmtree, work_dir, ignore_errors=True)
        return FileResponse(
            output_path,
            media_type="application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            filename=Path(file_name).with_suffix(".docx").name,
        )
    except HTTPException:
        shutil.rmtree(work_dir, ignore_errors=True)
        raise
    except Exception as exc:
        shutil.rmtree(work_dir, ignore_errors=True)
        raise HTTPException(status_code=500, detail=f"pdf2docx conversion failed: {exc}") from exc


@app.post("/convert/scanned-pdf-to-docx")
async def convert_scanned_pdf_to_docx(
    background_tasks: BackgroundTasks,
    file: UploadFile = File(...),
    language: str = Form("rus+eng"),
    dpi: int = Form(220),
):
    file_name = file.filename or "document.pdf"
    if not file_name.lower().endswith(".pdf"):
        raise HTTPException(status_code=400, detail="Only PDF files are supported")

    tesseract_path = find_tesseract()
    if tesseract_path is None:
        raise HTTPException(
            status_code=503,
            detail="Tesseract OCR was not found. Install Tesseract and add it to PATH.",
        )
    pytesseract.pytesseract.tesseract_cmd = str(tesseract_path)

    request_id = uuid4().hex
    work_dir = Path(tempfile.mkdtemp(prefix=f"ocr-pdf2docx-{request_id}-"))
    input_path = work_dir / "input.pdf"
    output_path = work_dir / "output.docx"

    try:
        content = await file.read()
        if not content:
            raise HTTPException(status_code=400, detail="Uploaded file is empty")
        input_path.write_bytes(content)

        render_dpi = max(120, min(400, dpi))
        document = Document()
        with fitz.open(input_path) as pdf:
            if pdf.page_count == 0:
                raise HTTPException(status_code=400, detail="PDF does not contain pages")

            for page_index, page in enumerate(pdf):
                pixmap = page.get_pixmap(dpi=render_dpi, alpha=False)
                image = Image.frombytes("RGB", [pixmap.width, pixmap.height], pixmap.samples)
                text = pytesseract.image_to_string(image, lang=language).strip()

                if page_index > 0:
                    document.add_page_break()
                if text:
                    for paragraph in text.splitlines():
                        document.add_paragraph(paragraph)
                else:
                    document.add_paragraph(f"[OCR did not recognize text on page {page_index + 1}]")

        document.save(output_path)
        if not output_path.exists() or output_path.stat().st_size == 0:
            raise HTTPException(status_code=500, detail="OCR did not create an output file")

        background_tasks.add_task(shutil.rmtree, work_dir, ignore_errors=True)
        return FileResponse(
            output_path,
            media_type="application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            filename=Path(file_name).with_suffix(".docx").name,
        )
    except HTTPException:
        shutil.rmtree(work_dir, ignore_errors=True)
        raise
    except pytesseract.TesseractError as exc:
        shutil.rmtree(work_dir, ignore_errors=True)
        raise HTTPException(status_code=500, detail=f"Tesseract OCR failed: {exc}") from exc
    except Exception as exc:
        shutil.rmtree(work_dir, ignore_errors=True)
        raise HTTPException(status_code=500, detail=f"OCR conversion failed: {exc}") from exc


def find_tesseract() -> Path | None:
    configured_path = os.getenv("TESSERACT_PATH")
    if configured_path:
        candidate = Path(configured_path)
        if candidate.is_file():
            return candidate

    if DEFAULT_TESSERACT_PATH.is_file():
        return DEFAULT_TESSERACT_PATH

    executable = shutil.which("tesseract")
    if executable:
        return Path(executable)

    candidates = [
        Path("C:/Aidar/Tesseract/tesseract.exe"),
        Path("C:/Program Files/Tesseract-OCR/tesseract.exe"),
        Path("C:/Program Files (x86)/Tesseract-OCR/tesseract.exe"),
        Path("D:/Tesseract/tesseract.exe"),
    ]
    for candidate in candidates:
        if candidate.is_file():
            return candidate
    return None
