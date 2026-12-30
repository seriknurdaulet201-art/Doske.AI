import os
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from google import genai

app = FastAPI(title="DOSKE AI API")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["POST", "GET"], allow_headers=["*"])

class ChatRequest(BaseModel):
    message: str

@app.get("/")
def health():
    return {"service": "DOSKE AI", "status": "ready"}

@app.post("/chat")
def chat(request: ChatRequest):
    key = os.getenv("GEMINI_API_KEY")
    if not key:
        raise HTTPException(status_code=503, detail="Gemini API key is not configured on the server")
    try:
        client = genai.Client(api_key=key)
        response = client.models.generate_content(
            model=os.getenv("GEMINI_MODEL", "gemini-2.5-flash"),
            contents=("Сен DOSKE AI атты қазақша сөйлейтін пайдалы көмекшісің. "
                      "Түсінікті әрі қауіпсіз жауап бер.\n\nПайдаланушы: " + request.message)
        )
        return {"reply": response.text or "Жауап алынбады."}
    except Exception:
        raise HTTPException(status_code=502, detail="Gemini қызметіне қосылу мүмкін болмады")
