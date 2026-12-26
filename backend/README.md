# TH18 Dragon Balloon AI — Python Backend

Optional FastAPI + SQLite + OpenCV (with Pillow fallback) backend powering:
- Village Screenshot Analysis (`POST /analyze-village`)
- Wall Screenshot Analysis (`POST /analyze-wall`)
- Manual Structure Corrections (`PUT /villages/{id}/structures`)
- Farming Session Resource Tracker (`POST /farming/record`, `GET /farming/statistics`)
- Configurable Village Recommendation Ranking (`POST /farming/recommend`)
- Balloon + Dragon Rider Attack Strategy (`GET /attack/strategy`)
- Wall Upgrade Progress & Session Estimator (`GET /wall-progress`, `PUT /wall-progress`)
- Resource Estimator (`GET /resource-estimate`)
- Service Health (`GET /health`)

## Run Locally
```bash
cd backend
python -m pip install -r requirements.txt
# Optional for native OpenCV contours:
# python -m pip install opencv-python-headless numpy
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```
On Android Emulator, connect to `http://10.0.2.2:8000`.
On a real Android phone on the same Wi-Fi, connect to `http://<YOUR_PC_IP>:8000`.

## Run Tests
```bash
cd backend
pytest -v
```

> All computer-vision detections and loot figures are clearly tagged `"estimated"` until manually verified by the player. No gameplay automation or accuracy claims are made.
