import io
import logging
from typing import Literal, Optional

import edge_tts
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("ovozchi-tts")

app = FastAPI(
    title="Ovozchi TTS API",
    description="O'zbek tili uchun bepul neyron Text-to-Speech (TTS) serveri",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["*"],
    allow_headers=["*"],
)

VOICES = [
    {
        "id": "uz-UZ-MadinaNeural",
        "name": "Madina",
        "gender": "Ayol",
        "locale": "uz-UZ",
        "description": "Yumshoq va aniq ayol ovozi",
    },
    {
        "id": "uz-UZ-SardorNeural",
        "name": "Sardor",
        "gender": "Erkak",
        "locale": "uz-UZ",
        "description": "Ravon va jiddiy erkak ovozi",
    },
]

ALLOWED_VOICE_IDS = {v["id"] for v in VOICES}


class TtsRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=5000, description="O'qiladigan matn")
    voice: Literal["uz-UZ-MadinaNeural", "uz-UZ-SardorNeural"] = Field(
        default="uz-UZ-MadinaNeural",
        description="Ovoz identifikatori",
    )
    rate: float = Field(
        default=1.0,
        ge=0.5,
        le=2.0,
        description="Nutq tezligi (0.5 dan 2.0 gacha)",
    )
    pitch: Optional[int] = Field(
        default=0,
        ge=-20,
        le=20,
        description="Ohang balandligi (Hz, -20 dan +20 gacha)",
    )


def format_rate(rate: float) -> str:
    percent = round((rate - 1.0) * 100)
    return f"+{percent}%" if percent >= 0 else f"{percent}%"


def format_pitch(pitch: int) -> str:
    return f"+{pitch}Hz" if pitch >= 0 else f"{pitch}Hz"


@app.get("/")
async def root():
    return {
        "service": "Ovozchi TTS API",
        "status": "ok",
        "voices_count": len(VOICES),
    }


@app.get("/health")
async def health():
    return {"status": "ok"}


@app.get("/voices")
async def get_voices():
    return {"voices": VOICES}


@app.post("/tts")
async def synthesize_speech(payload: TtsRequest):
    text = payload.text.strip()
    if not text:
        raise HTTPException(status_code=400, detail="Matn bo'sh bo'lishi mumkin emas.")

    if payload.voice not in ALLOWED_VOICE_IDS:
        raise HTTPException(status_code=400, detail="Noto'g'ri ovoz tanlandi.")

    rate_str = format_rate(payload.rate)
    pitch_str = format_pitch(payload.pitch or 0)

    try:
        communicate = edge_tts.Communicate(
            text=text,
            voice=payload.voice,
            rate=rate_str,
            pitch=pitch_str,
        )
        audio_buffer = io.BytesIO()
        async for chunk in communicate.stream():
            if chunk["type"] == "audio":
                audio_buffer.write(chunk["data"])

        audio_bytes = audio_buffer.getvalue()
        if not audio_bytes:
            raise HTTPException(
                status_code=502,
                detail="Audio yaratib bo'lmadi. Qaytadan urinib ko'ring.",
            )

        return StreamingResponse(
            io.BytesIO(audio_bytes),
            media_type="audio/mpeg",
            headers={
                "Content-Disposition": 'inline; filename="ovozchi.mp3"',
                "X-Ovozchi-Voice": payload.voice,
                "Content-Length": str(len(audio_bytes)),
            },
        )
    except HTTPException:
        raise
    except Exception as exc:
        logger.exception("TTS xatoligi: %s", exc)
        raise HTTPException(
            status_code=502,
            detail=f"TTS xizmatida xatolik yuz berdi: {exc}",
        ) from exc
