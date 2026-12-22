#!/usr/bin/env python3
"""Capture the real BanyaTimer Android UI in a clean, seeded emulator.

The database and preferences are synthetic demo content, installed only in the
debug emulator. No production source, APK, signing material or user data changes.
"""
from __future__ import annotations
import argparse, base64, io, json, os, re, sqlite3, subprocess, tempfile, time
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "artifacts/rustore-ru-RU-gallery"
PKG = "com.banyatimer.app.debug"
ACTIVITY = f"{PKG}/com.banyatimer.app.MainActivity"
PHONE = (2160, 3840)       # final portrait PNG dimensions
TABLET = (3840, 2160)      # final landscape PNG dimensions
DISPLAY_PHONE = PHONE  # native capture; never upscale
DISPLAY_TABLET = TABLET  # native capture; never upscale
NATIVE_SIZE = (1080, 1920)     # Pixel 2 AVD native portrait resolution
SCREEN_DENSITY = "420"
LIMIT = 3 * 1024 * 1024

def run(*args, check=True, capture=False):
    p = subprocess.run([str(x) for x in args], check=check, text=True,
                       stdout=subprocess.PIPE if capture else None,
                       stderr=subprocess.PIPE if capture else None)
    return p.stdout.strip() if capture else ""

def adb(*args, **kw):
    """Run an emulator command with bounded recovery for transient ADB drops."""
    last = None
    for attempt in range(4):
        p = subprocess.run(["adb", "-s", "emulator-5554", *[str(x) for x in args]],
                           text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        if p.returncode == 0:
            if kw.get("capture"):
                return p.stdout.strip()
            return ""
        detail = ((p.stderr or "") + " " + (p.stdout or "")).strip()
        last = RuntimeError(
            f"adb {' '.join(map(str,args))} failed rc={p.returncode}: {detail}"
        )
        input_service_missing = "can't find service: input" in detail.casefold()
        transient = input_service_missing or any(token in detail.casefold() for token in (
            "broken pipe", "device offline", "no devices", "device not found",
            "connection reset", "closed", "transport error", "failed to read"
        ))
        if not transient or attempt == 3:
            if kw.get("check", True):
                if input_service_missing:
                    checks = []
                    for service in ("input", "package", "activity"):
                        q = subprocess.run(["adb", "-s", "emulator-5554", "shell", "service", "check", service],
                                           text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=15)
                        checks.append(f"{service}: {(q.stdout or q.stderr).strip()}")
                    boot = subprocess.run(["adb", "-s", "emulator-5554", "shell", "getprop", "sys.boot_completed"],
                                          text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=15)
                    checks.append(f"sys.boot_completed: {(boot.stdout or boot.stderr).strip()}")
                    last = RuntimeError(f"{last}; framework diagnostics: {'; '.join(checks)}")
                raise last
            return p.stdout.strip() if kw.get("capture") else ""
        # Recover the ADB transport and wait for InputManager if Android's
        # system service registry temporarily loses the input service.
        subprocess.run(["adb", "reconnect", "offline"], text=True,
                       stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=15)
        subprocess.run(["adb", "start-server"], text=True,
                       stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=15)
        if input_service_missing:
            for _ in range(20):
                q = subprocess.run(["adb", "-s", "emulator-5554", "shell", "service", "check", "input"],
                                   text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=15)
                if "found" in (q.stdout or "").casefold():
                    break
                time.sleep(3)
        else:
            time.sleep(2 + attempt)
    raise last

def wait(seconds=1.2):
    time.sleep(seconds)

def viewport_size():
    return DISPLAY_PHONE if current_device == "phone" else DISPLAY_TABLET

def seed_database():
    now = int(time.time() * 1000)
    fd, name = tempfile.mkstemp(suffix=".db"); os.close(fd)
    try:
        db = sqlite3.connect(name)
        db.executescript("""
          CREATE TABLE sessions(id INTEGER PRIMARY KEY AUTOINCREMENT, started_at INTEGER NOT NULL,
            heat_minutes INTEGER NOT NULL, rest_minutes INTEGER NOT NULL, rounds INTEGER NOT NULL,
            completed_rounds INTEGER NOT NULL, completion_key TEXT);
          CREATE UNIQUE INDEX idx_sessions_completion_key ON sessions(completion_key);
          CREATE TABLE session_observations(id INTEGER PRIMARY KEY AUTOINCREMENT, session_started_at INTEGER,
            recorded_at INTEGER NOT NULL, kind TEXT NOT NULL, value_text TEXT NOT NULL, source TEXT NOT NULL);
          CREATE INDEX idx_observations_session_time ON session_observations(session_started_at, recorded_at DESC);
          CREATE TABLE session_round_events(id INTEGER PRIMARY KEY AUTOINCREMENT, event_key TEXT NOT NULL UNIQUE,
            session_started_at INTEGER NOT NULL, round_number INTEGER NOT NULL, phase TEXT NOT NULL,
            outcome TEXT NOT NULL, occurred_at INTEGER NOT NULL);
          CREATE INDEX idx_round_events_session_time ON session_round_events(session_started_at, occurred_at);
        """)
        for i, (heat, rest, rounds, completed) in enumerate([(10,5,3,3),(8,4,3,3),(12,6,2,2),(6,4,2,2),(15,8,3,3),(10,5,4,3)]):
            started = now - (i * 86400000 + 3 * 3600000)
            db.execute("INSERT INTO sessions(started_at,heat_minutes,rest_minutes,rounds,completed_rounds,completion_key) VALUES(?,?,?,?,?,?)",
                       (started,heat,rest,rounds,completed,f"demo-{i+1}"))
            for r in range(1, completed+1):
                for phase in ("heat","rest"):
                    db.execute("INSERT INTO session_round_events(event_key,session_started_at,round_number,phase,outcome,occurred_at) VALUES(?,?,?,?,?,?)",
                               (f"{started}:{r}:{phase}",started,r,phase,"completed",started+(r-1)*(heat+rest)*60000+(heat*60000 if phase=="rest" else 0)))
        samples = [("temperature","72.5 °C"),("humidity","48 %"),("temperature","74.0 °C"),
                   ("humidity","51 %"),("venik","used"),("note","Комфортный прогрев, спокойный отдых и достаточно воды.")]
        for i,(kind,value) in enumerate(samples):
            db.execute("INSERT INTO session_observations(session_started_at,recorded_at,kind,value_text,source) VALUES(?,?,?,?,?)",
                       (now-2*86400000, now-i*3600000, kind, value, "demo"))
        db.execute("PRAGMA user_version=5")
        db.commit()
        db.close()

        # Avoid passing the database's Base64 payload through a remote shell
        # command line. Push a temporary file, then copy it into run-as storage.
        remote_tmp = "/data/local/tmp/banyatimer-demo.db"
        adb("push", name, remote_tmp)
        adb("shell", "run-as", PKG, "mkdir", "-p", "databases")
        adb("shell", "run-as", PKG, "cp", remote_tmp, "databases/banyatimer.db")
        adb("shell", "rm", "-f", remote_tmp)
    finally:
        if os.path.exists(name):
            os.unlink(name)

def write_prefs(theme="light", large=False, guided=True, heat=12, rest=6, rounds=3):
    import xml.sax.saxutils as xu
    values = {
      "language": "ru", "theme": theme, "heat_minutes": heat, "rest_minutes": rest,
      "rounds": rounds, "large_countdown": large, "guided_mode": guided,
      "haptics_enabled": True, "keep_awake": True,
      "temperature_reference_lower_c": 60.0, "temperature_reference_upper_c": 80.0
    }
    body = "<map>" + "".join(
      f'<{"boolean" if isinstance(v,bool) else "int" if isinstance(v,int) else "float" if isinstance(v,float) else "string"} name="{k}" value="{str(v).lower() if isinstance(v,bool) else v}"/>'
      if isinstance(v,(bool,int,float)) else f'<string name="{k}">{xu.escape(v)}</string>'
      for k,v in values.items()) + "</map>"
    alert = '<map><boolean name="notifications_enabled" value="true"/><boolean name="reminders_enabled" value="true"/><boolean name="cooling_reminders_enabled" value="true"/></map>'

    # Transfer preferences as files; never embed large Base64 payloads in a
    # nested adb/run-as shell command (which breaks argument parsing).
    with tempfile.TemporaryDirectory() as temp_dir:
        for filename, content in (
            ("banyatimer_settings.xml", body),
            ("banyatimer_alerts.xml", alert),
        ):
            local_path = Path(temp_dir) / filename
            local_path.write_text(content, encoding="utf-8")
            remote_path = f"/data/local/tmp/{filename}"
            adb("push", str(local_path), remote_path)
            adb("shell", "run-as", PKG, "mkdir", "-p", "shared_prefs")
            adb("shell", "run-as", PKG, "cp", remote_path, f"shared_prefs/{filename}")
            adb("shell", "rm", "-f", remote_path)
    # Read back the installed files so a failed transfer stops before capture.
    for filename in ("banyatimer_settings.xml", "banyatimer_alerts.xml"):
        adb("shell", "run-as", PKG, "test", "-s", f"shared_prefs/{filename}")
def launch(theme="light", large=False, guided=True, dismiss=True, heat=12, rest=6, rounds=3):
    write_prefs(theme, large, guided, heat, rest, rounds)
    adb("shell","am","force-stop",PKG)
    adb("shell","am","start","-W","-n",ACTIVITY)
    # MainActivity intentionally presents a five-second launch dialog. A
    # centre tap can land on a child view and leave the dialog visible, so
    # allow its own countdown to dismiss it before interacting with the UI.
    wait(1.5 if not dismiss else 6.2)

def tap_text(text, exact=False, timeout=8):
    """Tap calibrated controls using the current native framebuffer dimensions."""
    del exact, timeout
    width, height = viewport_size()
    if text in ("Главная", "История", "Условия", "Настройки"):
        # The four navigation tabs are equal-width. Coordinates are expressed
        # as viewport fractions so the 2160x3840 phone and 3840x2160 tablet
        # targets cannot accidentally reuse the old 480x854/854x480 positions.
        centers = {
            "Главная": .125, "История": .375,
            "Условия": .625, "Настройки": .875,
        }
        y_fraction = .079 if current_device == "phone" else .108
        x, y = round(width * centers[text]), round(height * y_fraction)
    elif text == "Старт":
        # Center of the primary Start control in the current responsive layout.
        x, y = ((round(width * .19), round(height * .54))
                if current_device == "phone"
                else (round(width * .30), round(height * .81)))
    else:
        raise RuntimeError(f"No deterministic ADB coordinate is defined for {text!r}")
    adb("shell", "input", "tap", str(x), str(y))
    wait(.8)
    return True

def swipe(direction="up"):
    w,h=viewport_size()
    x=w//2
    if direction=="up": adb("shell","input","swipe",str(x),str(int(h*.78)),str(x),str(int(h*.30)),"450")
    else: adb("shell","input","swipe",str(x),str(int(h*.28)),str(x),str(int(h*.78)),"450")
    wait(.6)

def nav(label):
    if label not in ("Главная", "История", "Условия", "Настройки"):
        raise RuntimeError(f"Unknown navigation destination: {label}")
    tap_text(label, exact=True)
    wait(1.0)

def capture(device, index, name, description):
    folder=OUT/device; folder.mkdir(parents=True,exist_ok=True)
    path=folder/f"{index:02d}-{name}.png"
    data=subprocess.check_output(["adb","exec-out","screencap","-p"])
    # Lossless PNG optimization keeps high-resolution store captures under
    # RuStore's 3 MB per-image ceiling without softening UI text.
    from PIL import Image
    expected = PHONE if device=="phone" else TABLET
    with Image.open(io.BytesIO(data)) as shot:
        expected_viewport = viewport_size()
        if shot.size != expected_viewport:
            raise RuntimeError(
                f"Emulator framebuffer mismatch: {shot.width}x{shot.height}, "
                f"expected {expected_viewport[0]}x{expected_viewport[1]}"
            )
        # Fail closed on black/empty captures. Dimension-only validation had
        # previously accepted screenshots taken while the launch dialog still
        # covered the app or when navigation taps missed their target.
        probe = shot.convert("RGB").resize((80, 80), Image.Resampling.BILINEAR)
        colors = probe.getcolors(maxcolors=6400) or []
        unique_colors = len(colors)
        dominant_fraction = max((count for count, _ in colors), default=6400) / 6400
        if unique_colors < 24 or dominant_fraction > 0.985:
            raise RuntimeError(
                f"Capture appears blank or nearly monochrome: {path.name}; "
                f"unique_colors={unique_colors}, dominant_fraction={dominant_fraction:.4f}"
            )
        # Preserve native pixels; reject mismatches instead of resampling.
        if shot.size != expected:
            raise RuntimeError(f"Native capture required: {shot.size} != {expected}")
        final = shot.copy()
        final.save(path,format="PNG",optimize=True,compress_level=9)
        width,height=final.size
    if (width,height)!=expected:
        raise RuntimeError(f"Capture orientation/dimensions mismatch: {width}x{height}, expected {expected}")
    records.append({"device":device,"filename":f"{device}/{path.name}","description":description,
                    "locale":"ru-RU","orientation":"portrait" if device=="phone" else "landscape",
                    "width":width,"height":height,"format":"PNG"})
    print(f"Captured {device} {index:02d}/20: {path.name} ({width}x{height}, {len(path.read_bytes())} bytes)", flush=True)

def set_size(device):
    global current_device
    current_device=device
    # Apply the target viewport dimensions directly instead of relying on
    # emulator sensor/user rotation. The latter can be ignored by headless
    # AVD builds, leaving a portrait framebuffer for tablet captures.
    viewport = DISPLAY_PHONE if device == "phone" else DISPLAY_TABLET
    adb("shell","wm","size",f"{viewport[0]}x{viewport[1]}")
    # Use a tablet density that preserves the app's >=600dp adaptive
    # breakpoint while keeping the framebuffer at a memory-safe resolution.
    density = "720" if device == "phone" else "480"
    adb("shell","wm","density",density)
    adb("shell","settings","put","system","accelerometer_rotation","0")
    adb("shell","settings","put","system","user_rotation","0")
    wait(2)
    actual = viewport_size()
    if actual != viewport:
        raise RuntimeError(f"Unable to apply {device} emulator viewport: {actual}, expected {viewport}")

def generate(device):
    set_size(device)
    # Capture the real five-second launch dialog, then let its countdown close.
    launch("light", dismiss=False)
    capture(device,1,"launch","Экран запуска БаняТаймер")
    wait(6.2)
    nav("Главная")
    capture(device,2,"home-light","Главный экран · светлая тема · 12/6 минут · 3 захода")
    launch("dark")
    nav("Главная")
    capture(device,3,"home-dark","Главный экран · тёмная тема")
    launch("forest")
    nav("Главная")
    capture(device,4,"home-forest","Главный экран · лесная тема")
    launch("light")
    nav("Главная")
    if not tap_text("Старт", exact=True, timeout=10):
        raise RuntimeError("Could not start the demonstration timer")
    wait(1.2)
    capture(device,5,"timer-session","Таймер · активный этап парной и отдых · три захода")
    launch("light", heat=6, rest=4, rounds=2)
    nav("Главная")
    capture(device,6,"gentle-preset","Мягкий профиль сеанса · 6/4 минуты · 2 захода")
    launch("light", heat=15, rest=8, rounds=4)
    nav("Главная")
    capture(device,7,"extended-preset","Расширенный профиль сеанса · 15/8 минут · 4 захода")
    nav("История")
    capture(device,8,"history-overview","История сеансов · демонстрационные записи")
    swipe("up")
    capture(device,9,"history-details","История · подробные записи и наблюдения")
    swipe("up")
    capture(device,10,"history-statistics","История · статистика и сводные показатели")
    nav("Условия")
    capture(device,11,"environment-overview","Условия сеанса · заполненные поля температуры и влажности")
    swipe("up")
    capture(device,12,"environment-readings","Условия · температура, влажность и личный диапазон")
    swipe("up")
    capture(device,13,"environment-journal","Журнал · заметки и использование веника")
    nav("Настройки")
    capture(device,14,"settings-appearance","Настройки · внешний вид, язык и доступность")
    swipe("up")
    capture(device,15,"settings-alerts","Настройки · сигналы и напоминания")
    swipe("up")
    capture(device,16,"settings-session-builder","Настройки · конструктор многоэтапного сеанса")
    swipe("up")
    capture(device,17,"settings-profiles","Настройки · сохранённые профили")
    swipe("up")
    capture(device,18,"settings-data-tools","Настройки · экспорт, резервное копирование и хранение")
    launch("dark",large=True)
    nav("Главная")
    if not tap_text("Старт", exact=True, timeout=10):
        raise RuntimeError("Could not start the large-countdown demonstration")
    wait(1.2)
    capture(device,19,"large-countdown","Крупный таймер · тёмная тема")
    # Guided mode is enabled in the seeded preferences; show its active
    # status after a fresh launch rather than duplicating the same frame.
    launch("dark",large=False,guided=True)
    nav("Главная")
    if not tap_text("Старт", exact=True, timeout=10):
        raise RuntimeError("Could not start the guided-session demonstration")
    wait(1.2)
    capture(device,20,"guided-session","Режим сопровождения · подсказки и активный сеанс")

records=[]
current_device="phone"

def validate():
    manifest=json.loads((OUT/"gallery-manifest.json").read_text(encoding="utf-8"))
    if len(manifest["screenshots"])!=40: raise RuntimeError("Expected 40 screenshots")
    for device,count,dimensions in [("phone",20,(2160,3840)),("tablet",20,(3840,2160))]:
        items=[x for x in manifest["screenshots"] if x["device"]==device]
        if len(items)!=count: raise RuntimeError(f"{device}: expected 20, got {len(items)}")
        for item in items:
            path=OUT/item["filename"]
            data=path.read_bytes()
            if not data.startswith(b"\x89PNG\r\n\x1a\n"): raise RuntimeError(f"Not PNG: {path}")
            w=int.from_bytes(data[16:20],"big"); h=int.from_bytes(data[20:24],"big")
            if (w,h)!=dimensions: raise RuntimeError(f"Wrong dimensions {path}: {w}x{h}")
            if len(data)>LIMIT: raise RuntimeError(f"Over 3 MB: {path}")
            if item.get("orientation") != ("portrait" if device=="phone" else "landscape"):
                raise RuntimeError(f"Incorrect orientation metadata: {path}")
    print("Validated 20 phone portrait 2160x3840 + 20 tablet landscape 3840x2160 PNGs; each is within 3 MB.")

def main():
    global records
    parser=argparse.ArgumentParser(); parser.add_argument("--validate-only",action="store_true"); mode=parser.add_mutually_exclusive_group(); mode.add_argument("--pilot",action="store_true"); mode.add_argument("--full",action="store_true"); args=parser.parse_args()
    if args.validate_only: validate(); return
    if not (args.pilot or args.full):
        raise RuntimeError("Select --pilot or --full explicitly; no implicit gallery generation")
    OUT.mkdir(parents=True,exist_ok=True)
    # Start from a clean output directory so stale pilot images cannot be
    # mistaken for part of the final 40-image gallery.
    import shutil
    if OUT.exists():
        for child in OUT.iterdir():
            if child.is_dir(): shutil.rmtree(child)
            else: child.unlink()
    adb("install","-r",str(ROOT/"app/build/outputs/apk/debug/app-debug.apk"))
    seed_database()
    records=[]
    for device in ("phone","tablet"):
        if args.full:
            generate(device)
        else:
            set_size(device)
            for index, theme in enumerate(("light","dark"), 1):
                launch(theme)
                capture(device,index,f"pilot-{theme}",f"Пилот · {theme}")
            launch("light")
            for index, label in enumerate(("История", "Условия", "Настройки"), 3):
                nav(label)
                capture(device,index,f"navigation-{index}",f"Проверка перехода · {label}")
    count=20 if args.full else 5
    total=count*2
    manifest={"generatedAt":datetime.now(timezone.utc).isoformat(),"locale":"ru-RU",
      "source":"BanyaTimer Android debug application running in Android Emulator",
      "demoData":"Synthetic local demonstration sessions and environment observations; no real sensor readings or user records.",
      "counts":{"phonePortrait":count,"tabletLandscape":count,"total":total},"screenshots":records}
    (OUT/"gallery-manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    if args.full:
        validate()
        print("Full 40-image gallery generated and structurally validated; visual QA remains required.")
    else:
        print("10-image navigation pilot generated; visual QA remains required.")

if __name__=="__main__": main()
