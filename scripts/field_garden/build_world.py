"""Build and reopen a new 26.1.2 Field Garden with a private loopback server."""
import argparse
import gzip
import json
import os
from pathlib import Path
import queue
import shutil
import subprocess
import tempfile
import threading
import time
import zipfile

from layout import PLOTS, WORLD, write_pack

VERSION = "26.1.2.130"
REGION = "-80 -80 79 79"


def make_server(runtime, mods, parent, name):
    if "eula=true" not in (runtime / "eula.txt").read_text().splitlines():
        raise ValueError("Use a configured server with its EULA already accepted")
    server = Path(tempfile.mkdtemp(prefix="garden-", dir=parent))
    print("Private server", server, flush=True)
    shutil.copytree(runtime / "libraries", server / "libraries")
    shutil.copyfile(runtime / "eula.txt", server / "eula.txt")
    (server / "mods").mkdir()
    for mod in ("florafauna", "frenchies", "hammer"):
        jar, = mods.glob(f"{mod}-26.1.2-neoforge-*.jar")
        print("Using", jar.name, flush=True)
        shutil.copyfile(jar, server / "mods" / jar.name)
    terrain = {"biome": "minecraft:plains", "features": False, "lakes": False,
               "layers": [{"block": "minecraft:" + block, "height": height}
                          for block, height in [("bedrock", 1), ("stone", 123), ("dirt", 3), ("grass_block", 1)]],
               "structure_overrides": []}
    properties = [
        "server-ip=127.0.0.1", "server-port=0", "online-mode=false", "pause-when-empty-seconds=-1",
        "enable-command-block=true", "spawn-protection=0", "simulation-distance=3", "view-distance=3",
        "gamemode=creative", "difficulty=easy", "level-seed=8675309", "generate-structures=false",
        "level-type=minecraft:flat", "level-name=" + name, "generator-settings=" + json.dumps(terrain),
    ]
    (server / "server.properties").write_text("\n".join(properties) + "\n", encoding="utf8")
    return server


def verify(probe):
    probe("if block 0 63 5 tuff_bricks if block 0 64 5 air if block 0 65 5 air "
          "if block -3 64 3 crafting_table if block -6 65 -5 florafauna:resonant_bloom "
          "if block 4 65 -5 florafauna:threadroot", "spawn")
    probe('if data block -2 64 4 Book.components."minecraft:written_book_content".pages[5] '
          'if entity @e[type=minecraft:text_display,tag=field_garden_title] '
          'if block 2 65 4 stone_button if block 2 64 4 command_block', "guide")
    probe("if items block 3 64 3 container.0 bone_meal if items block -4 64 3 container.0 oak_planks", "supplies")
    for key, (x, z, _) in PLOTS.items():
        probe(f"if block {x+2} 64 {z} air if block {x+2} 65 {z} air "
              f"if block {x+2} 64 {z+1} lectern[has_book=true] "
              f"if block {x+1} 65 {z-3} stone_button", key)
    probe('if block -13 64 -34 barrel{Items:[{Slot:0b,id:"florafauna:symbiotic_pollen",count:1},'
          '{Slot:2b,id:"minecraft:amethyst_shard",count:17},{Slot:3b,id:"minecraft:iron_boots"},'
          '{Slot:4b,id:"minecraft:copper_ingot",count:3}]} '
          'if block -12 64 -30 chest{Items:[{Slot:18b,id:"florafauna:symbiotic_pollen",count:64}]} '
          'if block -14 64 -30 florafauna:cocoon_chamber if data block -15 64 -34 Book.components."minecraft:written_book_content".pages[0]', "recovery-kit")
    probe("if items block 31 64 7 container.0 florafauna:mob_input "
          "if items block 31 64 7 container.1 florafauna:mob_output "
          "if items block 11 64 23 container.0 florafauna:tier2_mining_anchor "
          "if block -17 64 28 florafauna:item_input if block -15 64 28 florafauna:storage_anchor", "automation")
    probe("if block -17 64 60 florafauna:tier2_mining_anchor if block -8 64 60 florafauna:tier1_mining_anchor "
          "unless data block -17 64 60 pod_positions[0] unless data block -8 64 60 pod_positions[0] "
          "unless entity @e[type=minecraft:item]", "clean-anchors")
    probe('if block -19 64 59 hopper{Items:[{id:"minecraft:cobblestone",count:3}]}', "hopper", 5)
    probe("if items block -13 64 -66 container.0 hammer:hammer "
          "if items block 11 64 -34 container.0 frenchies:frenchie_spawn_egg", "companions")


def run(server, java, build):
    args = "win_args.txt" if os.name == "nt" else "unix_args.txt"
    process = subprocess.Popen([java, "-Xmx2G", f"@libraries/net/neoforged/neoforge/{VERSION}/{args}", "nogui"],
                               cwd=server, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                               text=True, encoding="utf8", errors="replace")
    lines = queue.Queue()

    def read():
        with (server / ("build.log" if build else "reopen.log")).open("w", encoding="utf8") as log:
            for line in process.stdout:
                log.write(line)
                lines.put(line)
        lines.put(None)

    threading.Thread(target=read, daemon=True).start()

    def send(command):
        process.stdin.write(command + "\n")
        process.stdin.flush()

    def wait(marker, timeout=120):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            try:
                line = lines.get(timeout=max(0.1, deadline - time.monotonic()))
            except queue.Empty:
                break
            if line is None or "Failed to load function garden:" in line or "Failed to parse function garden:" in line:
                raise RuntimeError(f"Check server logs in {server}: {line}")
            if marker in line:
                return line
        raise TimeoutError(marker)

    def probe(condition, name, attempts=1):
        for _ in range(attempts):
            send(f"execute {condition} run say checked-{name}-ok")
            try:
                wait(f"[Server] checked-{name}-ok", 3)
                print("Checked", name, flush=True)
                return
            except TimeoutError:
                pass
        raise RuntimeError(f"Failed {name}: {condition}")

    try:
        wait('For help, type "help"')
        send("forceload add " + REGION)
        chunks = " ".join(f"if loaded {x} 64 {z}" for x in range(-80, 80, 16) for z in range(-80, 80, 16))
        probe(chunks, "loaded", 35)
        if build:
            send("function garden:build")
            send("say garden-done")
            wait("[Server] garden-done")
        verify(probe)
        send("gamerule minecraft:block_drops")
        if "true" not in wait("Gamerule block_drops", 5):
            raise RuntimeError("Practice plots require block drops")
        send("gamerule minecraft:keep_inventory")
        if "false" not in wait("Gamerule keep_inventory", 5):
            raise RuntimeError("Husk recovery requires keep_inventory off")
        if not build:
            # Only touch the reopened test copy. Drive the same travel functions players use.
            send("summon marker 0 64 0 {Tags:[garden_probe]}")
            for key, (x, z, _) in PLOTS.items():
                send(f"execute as @e[tag=garden_probe,limit=1] run function garden:{key}")
                probe(f"if entity @e[tag=garden_probe,x={x+2.5},y=64,z={z+0.5},distance=..0.1]", "visit-" + key)
            send("execute as @e[tag=garden_probe,limit=1] run function garden:home")
            probe("if entity @e[tag=garden_probe,x=0.5,y=64,z=5.5,distance=..0.1]", "return-home")
            send("kill @e[tag=garden_probe]")
        send("forceload remove all")
        send("save-all flush")
        wait("Saved the game")
        send("stop")
        if process.wait(timeout=90):
            raise RuntimeError("Server failed on shutdown")
    finally:
        if process.poll() is None:
            try:
                send("stop")
                process.wait(timeout=45)
            except (OSError, subprocess.TimeoutExpired):
                process.kill()
                process.wait()


def export(world, path):
    # Dedicated servers turn off singleplayer commands. Enable the saved travel shortcuts.
    level = world / "level.dat"
    raw = gzip.decompress(level.read_bytes())
    tag = b"\x01\x00\x0dallowCommands"
    if raw.count(tag) != 1:
        raise ValueError("Unexpected level.dat format")
    level.write_bytes(gzip.compress(raw.replace(tag + b"\x00", tag + b"\x01"), mtime=0))
    with zipfile.ZipFile(path, "x", zipfile.ZIP_DEFLATED, compresslevel=3) as archive:
        for file in sorted(world.rglob("*")):
            if file.is_file() and file.name not in {"session.lock", "level.dat_old", "build.mcfunction"}:
                archive.write(file, file.relative_to(world.parent))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("runtime", type=Path)
    parser.add_argument("mods", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--java", default="java")
    parser.add_argument("--work-dir", type=Path)
    parser.add_argument("--edition", type=int, default=1, help="Append a fresh edition number for later installs")
    args = parser.parse_args()
    if args.edition < 1:
        parser.error("Choose a positive edition")
    name = WORLD if args.edition == 1 else f"{WORLD} {args.edition}"
    if args.output.exists():
        parser.error("Choose a new archive name")
    server = make_server(args.runtime, args.mods, args.work_dir, name)
    world = server / name
    write_pack(world)
    run(server, args.java, True)
    archive = server / "garden.zip"
    export(world, archive)
    # Load the actual exported save, after removing all construction functions.
    world.rename(server / "before-export")
    with zipfile.ZipFile(archive) as packed:
        packed.extractall(server)
    run(server, args.java, False)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with archive.open("rb") as src, args.output.open("xb") as dest:
        shutil.copyfileobj(src, dest)
    print("Verified", args.output)


if __name__ == "__main__":
    main()
