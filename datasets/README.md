# Drying Kinetics Preset Datasets (`datasets/`)

## Scientific Provenance & Honesty Disclosure

> **Important Provenance Note (`SYNTHETIC_CALIBRATED_DEMO`):**
> The three CSV files bundled in this repository (`ginger.csv`, `beetroot.csv`, `oyster_mushroom.csv`) are **calibrated representative thin-layer drying time-series** generated for deterministic local development, CI testing, and portfolio demonstration. They reflect the experimental temperature regimes, sample geometries, mass loadings, and thin-layer drying curve shapes reported in the open-access Mendeley Data studies cited below, **not** verbatim raw laboratory spreadsheets.
>
> To run against raw experimental spreadsheets directly, download the original files from the Mendeley DOIs below and replace the corresponding CSV using the schema specification in Section 2 (or upload them directly through `POST /api/v1/batches/{id}/kinetics/fit`).

---

## 1. Reference Scientific Sources (Mendeley Data)

| Preset Key | File | Commodity & Experimental Context | Reference DOI |
| :--- | :--- | :--- | :--- |
| `ginger` | `ginger.csv` | **Ginger Slices (2 mm)** — Forced-air convective drying at **60 °C** (*Drying kinetics (MR) data and AI model scripts for ethanol-pretreated beetroot and ginger*, S. Granella) | `10.17632/zkvb73tn79.2` |
| `beetroot` | `beetroot.csv` | **Beetroot Cubes (10 mm)** — Forced-air convective drying at **65 °C** (*Drying kinetics (MR) data and AI model scripts for ethanol-pretreated beetroot and ginger*, S. Granella) | `10.17632/zkvb73tn79.2` |
| `oyster_mushroom` | `oyster_mushroom.csv` | **Oyster Mushroom (*Pleurotus ostreatus*, ~200 g tray loading)** — Convective tray drying at **60 °C** (*Data on drying kinetics, moisture sorption isotherm, composition study of Ethiopian oyster mushroom drying in tray dryer*) | `10.17632/y8yrky75b2.1` |

---

## 2. CSV Schema Specification

Custom CSV uploads and preset files follow a clean 4-column header (UTF-8, with or without BOM):

```csv
time_min,moisture_ratio,weight_g,temp_c
0,1.0000,200.00,60.0
15,0.8245,169.46,60.0
```

### Column Rules
- `time_min` *(Required)*: Elapsed drying time in minutes (`>= 0`, strictly increasing, minimum **5** rows).
- `moisture_ratio` *(Required unless `weight_g` is provided)*: Dimensionless Moisture Ratio ($MR \in [0, 1.5]$).
- `weight_g` *(Required unless `moisture_ratio` is provided)*: Sample weight in grams (`>= 0`). When `moisture_ratio` is omitted, `ml-engine` derives $MR(t) = (W_t - W_{\min}) / (W_0 - W_{\min})$ and marks `moistureRatioSource = "DERIVED_FROM_WEIGHT"`.
- `temp_c` *(Optional; alias `temperature_c` also accepted)*: Observed chamber temperature in °C.
