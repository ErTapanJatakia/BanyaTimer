#!/usr/bin/env python3
"""Capture the real BanyaTimer Android UI in a clean, seeded emulator.

The database and preferences are synthetic demo content, installed only in the
debug emulator. No production source, APK, signing material or user data changes.
"""
from __future__ import annotations
import argparse, base64, io, json, os, re, sqlite3, subprocess, tempfile, time, xml.etree.ElementTree as ET
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "artifacts/rustore-ru-RU-gallery"
PKG = "com.banyatimer.app.debug"
ACTIVITY = f"{PKG}/com.banyatimer.app.MainActivity"
PHONE = (2160, 3840)       # final portrait PNG dimensions
TABLET = (3840, 2160)      # final landscape PNG dimensions
DISPLAY_PHONE = (720, 1280)   # emulator render size; avoids UIAutomator OOM
DISPLAY_TABLET = (1280, 720)  # rotated emulator render size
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

def dump_ui():
    remote = "/data/local/tmp/banyatimer-window.xml"
    # Capture hierarchy in the shell-owned temporary directory, then stream
    # it over exec-out. This avoids adb pull permission/transport quirks on
    # recent emulator images. Keep explicit diagnostics for every failure.
    last_error = None
    for _ in range(5):
        try:
            p = subprocess.run(["adb","shell","uiautomator","dump","--compressed",remote],
                               text=True,stdout=subprocess.PIPE,stderr=subprocess.PIPE,
                               timeout=45)
            if p.returncode != 0:
                last_error = RuntimeError(
                    f"uiautomator dump rc={p.returncode}: {(p.stdout or '')} {(p.stderr or '')}"
                )
            else:
                streamed = subprocess.run(["adb","exec-out","cat",remote],
                                          stdout=subprocess.PIPE,stderr=subprocess.PIPE,
                                          timeout=20)
                if streamed.returncode == 0 and streamed.stdout.strip():
                    try:
                        return ET.fromstring(streamed.stdout)
                    except ET.ParseError as exc:
                        last_error = RuntimeError(f"Invalid streamed UI XML: {exc}")
                else:
                    # Fallback to adb pull, preserving the actual failure.
                    with tempfile.NamedTemporaryFile() as f:
                        pull = subprocess.run(["adb","pull",remote,f.name],text=True,
                                               stdout=subprocess.PIPE,stderr=subprocess.PIPE,
                                               timeout=20)
                        if pull.returncode == 0:
                            try:
                                return ET.parse(f.name).getroot()
                            except ET.ParseError as exc:
                                last_error = RuntimeError(f"Invalid pulled UI XML: {exc}")
                        else:
                            last_error = RuntimeError(
                                f"adb exec-out cat rc={streamed.returncode}; "
                                f"adb pull rc={pull.returncode}: {pull.stderr}"
                            )
        except (subprocess.TimeoutExpired, OSError) as exc:
            last_error = exc
        wait(1.5)
    raise RuntimeError(f"Unable to obtain Android UI hierarchy after retries: {last_error}")

def tap_text(text, exact=False, timeout=8):
    end = time.time()+timeout
    last_labels = []
    while time.time()<end:
        root=dump_ui()
        nodes=list(root.iter("node"))
        last_labels=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip()
                     for n in nodes if (n.attrib.get("text") or n.attrib.get("content-desc"))]
        for node in nodes:
            # UIAutomator may expose a selected tab as text="Главная" and
            # content-desc="Выбрано: Главная". Comparing their concatenation
            # to the exact tab label incorrectly rejects the selected tab.
            node_text=node.attrib.get("text","").strip()
            node_desc=node.attrib.get("content-desc","").strip()
            match = (node_text == text or node_desc == text) if exact else (
                text.casefold() in node_text.casefold() or text.casefold() in node_desc.casefold()
            )
            if match:
                # Android UIAutomator sometimes marks the child TextView as
                # non-clickable even though its enclosing Button is clickable.
                # Tapping the centre of the matched visible text bounds works
                # for both cases and avoids depending on accessibility flags.
                m=re.search(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.attrib.get("bounds",""))
                if m:
                    x1,y1,x2,y2=map(int,m.groups())
                    if x2>x1 and y2>y1:
                        adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
                        wait(.5)
                        return True
        wait(.4)
        # Some home/settings controls sit below the fold on portrait screens.
        if int((time.time() - (end-timeout)) * 10) % 20 == 0:
            swipe("up")
    print("UI labels observed while searching for",repr(text),":",last_labels[:100])
    return False

def tap_hint(hint, timeout=10):
    end=time.time()+timeout
    while time.time()<end:
        root=dump_ui()
        for node in root.iter("node"):
            if hint.casefold() in " ".join(node.attrib.get(k,"") for k in ("hint","content-desc","text")).casefold():
                m=re.search(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.attrib.get("bounds",""))
                if m:
                    x1,y1,x2,y2=map(int,m.groups())
                    adb("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2)); wait(.3); return True
        swipe("up")
    raise RuntimeError(f"Input field not found: {hint}")

def enter_hint(hint, value):
    if not tap_hint(hint): raise RuntimeError(f"Could not focus field: {hint}")
    adb("shell","input","text",value.replace(" ","%s"))
    wait(.3)

def swipe(direction="up"):
    w,h=viewport_size()
    x=w//2
    if direction=="up": adb("shell","input","swipe",str(x),str(int(h*.78)),str(x),str(int(h*.30)),"450")
    else: adb("shell","input","swipe",str(x),str(int(h*.28)),str(x),str(int(h*.78)),"450")
    wait(.6)

def nav(label):
    # Navigate through the app's actual accessible controls. Fixed coordinates
    # are unreliable across compact phone navigation, tablet navigation,
    # density changes and Android window insets.
    markers = {
        "Главная": ("Старт", "Быстрый старт"),
        "История": ("Статистика сеансов", "История по заходам"),
        "Условия": ("Условия и журнал сеанса", "Температура °C"),
        "Настройки": ("Внешний вид, язык и доступность", "Уведомления таймера в фоне"),
    }
    if label not in markers:
        raise RuntimeError(f"Unknown navigation destination: {label}")
    if not tap_text(label, exact=True, timeout=15):
        raise RuntimeError(f"Could not activate the {label} navigation button")
    wait(1.2)
    root = dump_ui()
    visible = " ".join(
        (node.attrib.get("text", "") + " " + node.attrib.get("content-desc", "")).strip()
        for node in root.iter("node")
    )
    if not any(marker.casefold() in visible.casefold() for marker in markers[label]):
        raise RuntimeError(
            f"Navigation to {label} did not expose its expected page content; "
            f"visible UI excerpt: {visible[:1200]}"
        )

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
        # Capture the real running app at a resource-safe framebuffer size,
        # then upscale the complete screenshot (not a mockup) to RuStore's
        # required dimensions. This avoids UIAutomator's exit-137 OOM at 4K.
        final = shot.resize(expected, Image.Resampling.LANCZOS)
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
    density = "280" if device == "phone" else "160"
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
    parser=argparse.ArgumentParser(); parser.add_argument("--validate-only",action="store_true"); args=parser.parse_args()
    if args.validate_only: validate(); return
    OUT.mkdir(parents=True,exist_ok=True)
    adb("install","-r",str(ROOT/"app/build/outputs/apk/debug/app-debug.apk"))
    seed_database()
    records=[]
    for device in ("phone","tablet"): generate(device)
    manifest={"generatedAt":datetime.now(timezone.utc).isoformat(),"locale":"ru-RU",
      "source":"BanyaTimer Android debug application running in Android Emulator",
      "demoData":"Synthetic local demonstration sessions and environment observations; no real sensor readings or user records.",
      "counts":{"phonePortrait":20,"tabletLandscape":20,"total":40},"screenshots":records}
    (OUT/"gallery-manifest.json").write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    validate()

if __name__=="__main__": main()
