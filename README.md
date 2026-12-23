# ANWAR CORPORATION — Official Corporate Portal

Production-ready, zero-dependency Java HTTP server (`com.sun.net.httpserver.HttpServer`) serving the official corporate portal for **ANWAR CORPORATION**.

## Verified Corporate Particulars

- **Company Name:** ANWAR CORPORATION (`Limited`, under Companies Act XVIII of 1994)
- **Registration ID:** `731902581`
- **Incorporation No.:** `C-174802/2019`
- **Incorporation Date:** `18 August 2019`
- **Certificate Issue:** `Issue No. 169856` (`20/08/2019`)
- **Authority:** Registrar of Joint Stock Companies and Firms, Bangladesh
- **Registered Office:** `Ka 61/6 Nodda Dhaka, 1212 Bangladesh`

## Project Layout

- `src/main/java/com/anwarcorp/server/` — Java HTTP server, security headers, static asset handler (`ETag` + traversal guard), JSON APIs, and inquiry persistence.
- `src/test/java/com/anwarcorp/server/ServerTest.java` — End-to-end automated Java test suite.
- `public/` — Corporate HTML, CSS, progressive vanilla JS, SVG crest favicon, and `robots.txt`.
- `res/` — OpsTrack Privacy Policy (`privacy.html`) and Terms & Conditions (`term_conditions.html`).
- `data/` — JSON Lines persistence directory (`inquiries.jsonl`) created when inquiries are submitted.

## Quick Start

```bash
# Run automated test suite
bash test.sh

# Build and start production server (defaults to port 8080)
PORT=8080 bash run.sh
```

## Endpoints

- `GET /` — Corporate portal landing page
- `GET /res/privacy.html` (aliases `/privacy.html`, `/privacy`) — OpsTrack Privacy Policy
- `GET /res/term_conditions.html` (aliases `/term_conditions.html`, `/terms`) — OpsTrack Terms & Conditions
- `GET /api/company` — Verified entity metadata in JSON
- `GET /api/health` — Service health status JSON
- `POST /api/inquiries` — Validated corporate inquiry intake (`application/json` or form submission)

# Anowar_corporation
# Anowar_corporation
# Anowar_corporation
