import os, sys, subprocess, time, re, xml.etree.ElementTree as ET

DEV = "a7692e6a"
OUT = r"C:/3.Personal/huJrs/prototype/promo/real"
os.makedirs(OUT, exist_ok=True)

def adb(*args, timeout=25):
    return subprocess.run(["adb", "-s", DEV] + list(args), capture_output=True, timeout=timeout).stdout

def shot(name):
    raw = adb("exec-out", "screencap", "-p", timeout=30)
    p = os.path.join(OUT, name + ".png")
    open(p, "wb").write(raw)
    return p

def ui_nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/_ui_promo.xml", timeout=25)
    xml = adb("shell", "cat", "/sdcard/_ui_promo.xml", timeout=20).decode("utf-8", errors="replace")
    nodes = []
    try:
        root = ET.fromstring(xml)
        for el in root.iter("node"):
            txt = el.attrib.get("text", "")
            desc = el.attrib.get("content-desc", "")
            b = el.attrib.get("bounds", "")
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
            if not m: continue
            x1, y1, x2, y2 = map(int, m.groups())
            nodes.append({"text": txt, "desc": desc, "b": (x1, y1, x2, y2), "cx": (x1+x2)//2, "cy": (y1+y2)//2, "clickable": el.attrib.get("clickable") == "true"})
    except Exception as e:
        print("parse xml err:", e)
    return nodes

def tap(x, y):
    adb("shell", "input", "tap", str(int(x)), str(int(y)))

def tap_text(label, exact=True, index=0, contain_desc=False):
    nodes = ui_nodes()
    hits = []
    for n in nodes:
        t = n["text"] or (n["desc"] if contain_desc else "")
        if (t == label if exact else label in t):
            if n["b"][2] - n["b"][0] > 0 and n["b"][3] - n["b"][1] > 0:
                hits.append(n)
    if not hits:
        print(f"NOT FOUND tap_text: {label!r}")
        return False
    hits.sort(key=lambda n: n["b"][1])
    n = hits[min(index, len(hits)-1)]
    # prefer clickable parent-ish: just tap center
    print(f"tap {label!r} at ({n['cx']},{n['cy']}) bounds={n['b']}")
    tap(n["cx"], n["cy"])
    return True

def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.0)

def key_home():
    adb("shell", "input", "keyevent", "3")
    time.sleep(1.0)

def launch():
    adb("shell", "am", "start", "-n", "com.yiyu.app/.MainActivity")
    time.sleep(3.5)

if __name__ == "__main__":
    cmd = sys.argv[1]
    if cmd == "launch":
        launch()
        p = shot(sys.argv[2])
        print("saved", p)
        for n in ui_nodes()[:60]:
            if n["text"] or n["desc"]:
                print(" ", repr(n["text"]), repr(n["desc"]), n["b"])
