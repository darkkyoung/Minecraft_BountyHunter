"""Boot the exact release JAR in an empty, loopback-only vanilla/Fabric server."""
import hashlib
import json
import os
from pathlib import Path
import queue
import shutil
import subprocess
import tempfile
import threading
import time
import urllib.request

release = Path("release").resolve()
manifest = json.loads((release / "manifest.json").read_text(encoding="utf-8"))
log_dir = Path("build/packaged-server")
log_dir.mkdir(parents=True, exist_ok=True)
installer_url = "https://maven.fabricmc.net/net/fabricmc/fabric-installer/1.1.2/fabric-installer-1.1.2.jar"
installer_sha256 = "61e035bf7bf70153e127440ce34de47c9036f0a2d0c65d1529454bd35ceefe4f"

with tempfile.TemporaryDirectory(prefix="bountyhunter-packaged-server-") as temp:
    root = Path(temp)
    with urllib.request.urlopen(installer_url, timeout=60) as response:
        installer = response.read(4 * 1024 * 1024)
    if hashlib.sha256(installer).hexdigest() != installer_sha256:
        raise ValueError("Fabric installer digest mismatch")
    (root / "installer.jar").write_bytes(installer)
    subprocess.run(["java", "-jar", "installer.jar", "server", "-mcversion", manifest["minecraftVersion"],
                    "-loader", manifest["loaderVersion"], "-downloadMinecraft", "-dir", str(root)],
                   cwd=root, check=True, timeout=240)
    (root / "mods").mkdir(exist_ok=True)
    for i, payload in enumerate(manifest["files"]):
        if payload["role"] not in ("bountyhunter", "fabricApi"):
            continue
        source = release / payload["name"] if payload["role"] == "bountyhunter" else release / "validation-cache" / f"payload-{i}.bin"
        if hashlib.sha256(source.read_bytes()).hexdigest() != payload["sha256"]:
            raise ValueError("Prepared JAR digest mismatch: " + source.name)
        shutil.copyfile(source, root / "mods" / payload["name"])
    (root / "eula.txt").write_text("eula=true\n")
    (root / "server.properties").write_text("server-ip=127.0.0.1\nserver-port=0\nlevel-type=minecraft:flat\nview-distance=2\nsimulation-distance=2\n")
    env = dict(os.environ, LC_ALL="C.UTF-8")
    with subprocess.Popen(["java", "-Xms512M", "-Xmx1800M", "-Dfile.encoding=UTF-8", "-jar",
                           "fabric-server-launch.jar", "nogui"], cwd=root, env=env, text=True,
                          encoding="utf-8", errors="replace", stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, stdin=subprocess.PIPE, bufsize=1) as server:
        lines = queue.Queue()
        def drain():
            for line in server.stdout:
                lines.put(line)
            lines.put(None)
        threading.Thread(target=drain, daemon=True).start()
        started = reported = False
        deadline = time.monotonic() + 240
        try:
            with (log_dir / "console.log").open("w", encoding="utf-8") as output:
                while time.monotonic() < deadline:
                    try:
                        line = lines.get(timeout=2)
                    except queue.Empty:
                        continue
                    if line is None:
                        break
                    output.write(line)
                    print(line, end="", flush=True)
                    if not started and 'Done (' in line and 'For help' in line:
                        server.stdin.write("bountyhunter version\n")
                        server.stdin.flush()
                        started = True
                    elif started and not reported and ("바운티 헌터 " + manifest["modVersion"]) in line and "첫 실행 개발 빌드" in line:
                        reported = True
                        server.stdin.write("stop\n")
                        server.stdin.flush()
                if not reported or server.wait(timeout=30) != 0:
                    raise RuntimeError("Packaged server did not reply to the version command and stop normally")
        finally:
            if server.poll() is None:
                server.kill()
                server.wait()
print("PASS: release JAR loaded without the GameTest mod; Korean command reply and clean shutdown")
