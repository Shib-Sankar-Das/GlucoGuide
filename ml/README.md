# ML artifacts (diabetes risk model)

These notebooks, datasets and serialized models document how the diabetes-risk
model behind the in-app **Predictor** was trained and exported.

They are kept here **for reproducibility only**. They are intentionally **not**
bundled inside the app's `assets/` (where they previously added ~2.3 MB of dead
weight to every APK): prediction runs server-side via the hosted inference API,
so the device never needs these files.

| File | What it is |
|------|------------|
| `DiabetesPrediction (1).ipynb`, `DiabetesPredictionUpdatedDataset.ipynb` | Model-training notebooks |
| `api_for_android_app.ipynb` | Notebook for the hosted prediction API |
| `diabetes_model (1).pkl`, `scaler (1).pkl` | Trained model + feature scaler |
| `diabetes_2k (1).csv`, `diabetes_2k (2).csv`, `Copy of diabetes.csv` | Training datasets |
