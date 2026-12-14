import base64, hashlib, json, os, pathlib, re, subprocess, time, urllib.error, urllib.request

OUT = pathlib.Path("app/src/main/assets/english_audio")
OUT.mkdir(parents=True, exist_ok=True)
SRC = pathlib.Path("app/src/main/java/com/example/englishoasis")
MODEL = os.getenv("TTS_MODEL", "gemini-2.5-flash-preview-tts")
VOICE_EN = os.getenv("TTS_VOICE_EN", "Puck")
VOICE_AR = os.getenv("TTS_VOICE_AR", "Kore")
DELAY = float(os.getenv("DELAY_SECONDS", "4.5"))
MAX_FILES = int(os.getenv("MAX_FILES", "0"))
KEYS = [k.strip() for k in re.split(r"[\s,;]+", os.getenv("GEMINI_API_KEYS", "") + "\n" + os.getenv("GEMINI_API_KEY", "")) if k.strip()]
API_URL = f"https://generativelanguage.googleapis.com/v1beta/models/{MODEL}:generateContent"

def md5_key(t: str) -> str:
    return hashlib.md5(re.sub(r"\s+", " ", t.strip()).encode("utf-8")).hexdigest()[:12]

def call_tts(text: str, lang: str, key: str) -> tuple[bytes, str]:
    voice = VOICE_AR if lang == "ar" else VOICE_EN
    prompt = (f"اقرأ الشرح العربي التالي بصوت معلمة لطيفة وواضحة للأطفال بدون أي إضافات:\n{text}"
              if lang == "ar" else f"Read the following English text clearly, warmly, and slowly for young kids without adding anything:\n{text}")
    body = {"contents": [{"parts": [{"text": prompt}]}], "generationConfig": {"responseModalities": ["AUDIO"], "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": voice}}}}}
    req = urllib.request.Request(API_URL, data=json.dumps(body).encode(), headers={"Content-Type": "application/json", "x-goog-api-key": key})
    with urllib.request.urlopen(req, timeout=60) as r:
        data = json.loads(r.read().decode())
    for p in data["candidates"][0]["content"]["parts"]:
        if "inlineData" in p:
            return base64.b64decode(p["inlineData"]["data"]), p["inlineData"].get("mimeType", "")
    raise RuntimeError("No audio in response")

def save_mp3(raw: bytes, mime: str, target: pathlib.Path) -> bool:
    tmp = target.with_suffix(".raw"); tmp.write_bytes(raw)
    try:
        m = re.search(r"rate=(\d+)", mime); sr = m.group(1) if m else "24000"
        cmd = (["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", sr, "-ac", "1", "-i", str(tmp), "-c:a", "libmp3lame", "-b:a", "96k", str(target)]
               if ("pcm" in mime.lower() or "l16" in mime.lower()) else ["ffmpeg", "-y", "-loglevel", "error", "-i", str(tmp), "-c:a", "libmp3lame", "-b:a", "96k", str(target)])
        subprocess.run(cmd, check=True)
        return target.exists() and target.stat().st_size > 400
    finally:
        tmp.unlink(missing_ok=True)

def collect_items() -> list[tuple[str, str]]:
    items, seen = [], set()
    def add(txt: str, lang: str):
        t = re.sub(r"\s+", " ", txt.strip())
        if t and "$" not in t and (t, lang) not in seen:
            seen.add((t, lang)); items.append((t, lang))
    ph = (SRC / "EnglishPhonicsCatalog.kt").read_text("utf-8", errors="ignore")
    for b in ph.split("EnglishPhonicsLetter(")[1:]:
        g = lambda k: m.group(1) if (m := re.search(rf'\b{k}\s*=\s*"([^"]+)"', b)) else ""
        if g("phonicsSpeechText"): add(g("phonicsSpeechText"), "en")
        if g("arabicSoundHint"): add(g("arabicSoundHint"), "ar")
        if g("word") and g("sentence"): add(f'{g("word")}. {g("sentence")}', "en")
        if g("arabicWord") and g("arabicSentence"): add(f'{g("arabicWord")}. {g("arabicSentence")}', "ar")
    en_re = re.compile(r'\b(?:englishWord|exampleSentence|english|pipoPromptEnglish|pipoPraiseEnglish|englishPhrase|speakText)\s*=\s*"([^"]+)"')
    ar_re = re.compile(r'\b(?:arabicWord|arabicSentence|arabic|pipoPromptArabic)\s*=\s*"([^"]+)"')
    sp_re = re.compile(r'\bspeak(?:Normal|Slow)\s*\(\s*"([^"]+)"')
    for f in sorted(SRC.glob("*.kt")):
        c = f.read_text("utf-8", errors="ignore")
        for m in en_re.findall(c) + sp_re.findall(c): add(m, "en")
        if f.name != "EnglishPhonicsCatalog.kt":
            for m in ar_re.findall(c): add(m, "ar")
    return items

def main():
    items = collect_items()
    todo = [(t, l, OUT / f"{md5_key(t)}.mp3") for t, l in items if not ((OUT / f"{md5_key(t)}.mp3").exists() and (OUT / f"{md5_key(t)}.mp3").stat().st_size > 400)]
    print(f"English+Arabic Total: {len(items)} | Missing: {len(todo)}")
    if not KEYS or not todo: return
    ki, done, fail = 0, 0, 0
    for txt, lang, dst in todo:
        if MAX_FILES > 0 and done >= MAX_FILES: break
        ok = False
        for _ in range(max(len(KEYS) * 2, 3)):
            try:
                raw, mime = call_tts(txt, lang, KEYS[ki % len(KEYS)])
                if save_mp3(raw, mime, dst): ok = True; break
            except Exception as e:
                ki += 1; time.sleep(8 if "429" in str(e) else 3)
        if ok: done += 1; print(f"[{done}/{len(todo)}] OK ({lang}) {dst.name}")
        else: fail += 1; print(f"FAIL ({lang}) {dst.name}")
        time.sleep(DELAY)
    print(f"Finished English pack: done={done}, fail={fail}")

if __name__ == "__main__":
    main()
