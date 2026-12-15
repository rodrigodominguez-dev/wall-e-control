"""Public feature vocabulary only. Never print APK strings or account information."""
import sys, zipfile, re, pathlib
terms = "robot_b8 midea_b8 i5_sr cleanArea cleanedArea cleanTime cleanDuration waterLevel waterTank suctionPower fanSpeed cleanMode zigzag spotClean goHome mapData cleanMap trajectory filterLife sideBrushLife sensorStatus queryAuthStatus queryDeviceStatus getControlCmdWithParam getTokenAndKey".split()
for arg in sys.argv[1:]:
    found=set()
    with zipfile.ZipFile(arg) as z:
        for name in z.namelist():
            if not re.fullmatch(r"classes[0-9]*\.dex",name): continue
            blob=z.read(name).lower()
            found.update(t for t in terms if t.lower().encode() in blob)
    print(pathlib.Path(arg).name,sorted(found))
