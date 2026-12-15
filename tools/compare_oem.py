"""Read-only inventory. Output counts, library names and selected method signatures only."""
import pathlib, re, struct, sys, zipfile
words="robot_b8 midea_b8 robot_ midea_ i5_sr connectgyro i5c 750004ce org/eclipse/paho MqttClient MqttCallback getMqttBroker queryDeviceStatus queryAuthStatus getControlCmdWithParam queryDeviceState addStatusChangeListener setRobotCleanerMovement getTokenAndKey deviceToken httpurlconnection DatagramSocket setCleanMode pauseCleaning startCleaning stopCleaning goHome".split()
for path in sys.argv[1:]:
    with zipfile.ZipFile(path) as z:
        print(pathlib.Path(path).name)
        libs=sorted({n.split("/")[-1] for n in z.namelist() if n.endswith(".so") and re.search("midea|msmart|mqtt|mcloud|lua|vacuum|msdk|robot",n,re.I)})
        print("native",libs[:30])
        terms={w:0 for w in words}
        for n in z.namelist():
            if not re.fullmatch(r'classes\d*\.dex',n): continue
            d=z.read(n).lower()
            for w in words:terms[w]+=d.count(w.lower().encode())
        print("dex",terms)
        print("asset names", {q:sum(q in n.lower() for n in z.namelist() if n.startswith("assets/")) for q in ("b8","i5","lua","robot","mqtt")})
