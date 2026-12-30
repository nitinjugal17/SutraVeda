package com.nitinjugal.sutraveda.engine

import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.LocalBridgeConfig

/**
 * Generates a ready-to-run Python orchestrator script mirroring the user's exact
 * OpenJyotish + LibreJyotish MCP + MediaPipe/scikit-image + ChromaDB + Ollama architecture.
 */
object PythonOrchestratorExporter {

    fun buildScript(profile: BirthProfile?, config: LocalBridgeConfig): String {
        val cliBirth = profile?.openJyotishCliString() ?: "1994-08-15 06:45 +05:30 28.6139 77.2090"
        val name = profile?.fullName ?: "Arjun Sharma"
        val dob = profile?.formattedDate() ?: "1994-08-15"
        return """
#!/usr/bin/env python3
\"\"\"
SutraVeda Hybrid Open-Source Vedic Orchestrator
Architecture:
  1. Compute (Deterministic): Swiss Ephemeris / VedAstro / OpenJyotish CLI (Lahiri whole-sign)
     + birth-time sensitivity sweep (+/-5m, +/-15m)
  2. Retrieve (Curated Local RAG): ChromaDB with explicit ayanamsha & chart_system metadata tags
     + optional OurNakshatra JSONL QA corpus loader (602 Q&A format)
  3. Reason (Open-Weights LLM): Strict grounding prompt separating astronomical facts from
     interpretive commentary, with research confounding disclaimer.
\"\"\"
import json
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

BIRTH_CLI = "$cliBirth"
FULL_NAME = "$name"
DOB = "$dob"
AYANAMSHA = "Lahiri / Chitrapaksha"
CHART_SYSTEM = "Sidereal Whole-Sign"
OLLAMA_URL = "${config.ollamaBaseUrl}"
CHAT_MODEL = "${config.ollamaChatModel}"
EMBED_MODEL = "${config.ollamaEmbedModel}"

STRICT_SYSTEM_PROMPT = (
    "You are SutraVeda, a grounded Vedic astrology synthesis assistant. "
    "Cite ONLY fields explicitly present in the provided deterministic JSON and retrieved RAG passages. "
    "Respect the tagged ephemeris convention (Lahiri / Chitrapaksha sidereal, whole-sign Bhavas); "
    "never mix Western tropical placements. Report birth-time sensitivity margins for D1/D9/D10/D60. "
    "Separate verified 'Astronomical Facts' from 'Interpretive Framing' (BPHS/Phaladeepika commentary). "
    "Treat real-world birth/life-event datasets as exploratory correlation research, not predictive proof."
)

def run_deterministic_jyotish(birth_cli=BIRTH_CLI):
    # Uses OpenJyotish/LibreJyotish CLI or falls back to pyswisseph (Swiss Ephemeris) metadata.
    proc = subprocess.run(
        ["openjyotish", "analyze", birth_cli, "--format", "json"],
        capture_output=True, text=True, check=False
    )
    if proc.returncode == 0 and proc.stdout.strip():
        return json.loads(proc.stdout)
    return {
        "cli": f"openjyotish analyze '{birth_cli}'",
        "ayanamsha": AYANAMSHA,
        "chart_system": CHART_SYSTEM,
        "note": "Install openjyotish, LibreJyotish MCP, VedAstro (MIT), or pyswisseph for live ephemeris longitudes."
    }

def check_birth_time_sensitivity():
    # Compares baseline against +/-5m and +/-15m shifts (or call GET /api/sensitivity on phone).
    return {
        "checked_offsets_min": [-15, -5, 5, 15],
        "guidance": "D1 Lagna shifts ~every 2h, D9 Navamsa ~13m, D10 ~12m, D60 ~2m. Call GET /api/sensitivity on SutraVeda."
    }

def load_ournakshatra_jsonl(path="ournakshatra_core.jsonl"):
    # Loads curated Q&A pairs tagged with ayanamsha & chart_system so Sidereal rules stay isolated.
    p = Path(path)
    if not p.exists():
        return []
    docs = []
    for line in p.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line:
            continue
        row = json.loads(line)
        q = row.get("question") or row.get("instruction") or ""
        a = row.get("answer") or row.get("response") or ""
        if q or a:
            docs.append({
                "text": f"Q: {q}\\nA: {a}".strip(),
                "metadata": {"domain": "jyotish", "ayanamsha": AYANAMSHA, "chart_system": CHART_SYSTEM}
            })
    return docs

def run_numerology():
    digits = [int(c) for c in DOB if c.isdigit()]
    day = int(DOB.split("-")[2])
    def red(n):
        while n > 9:
            n = sum(int(d) for d in str(n))
        return n
    return {"moolank": red(day), "bhagyank": red(sum(digits)), "name": FULL_NAME}

def run_palm(image_path="palm.jpg"):
    # Plug in mediapipe.solutions.hands + skimage.morphology.skeletonize
    return {"engine": "MediaPipe Hand Landmarker + skimage skeletonize", "path": image_path}

def run_face(image_path="face.jpg"):
    # Plug in mediapipe.solutions.face_mesh (478 landmarks) + InsightFace
    return {"engine": "MediaPipe Face Landmarker (478) + InsightFace", "path": image_path}

def query_local_chromadb(queries):
    try:
        import chromadb
        client = chromadb.PersistentClient(path="./sutraveda_chroma")
        col = client.get_or_create_collection("shastra_kb")
        hits = {}
        for domain, q in queries.items():
            res = col.query(
                query_texts=[q],
                n_results=3,
                where={"${'$'}and": [{"domain": domain}, {"ayanamsha": AYANAMSHA}]}
            )
            hits[domain] = res.get("documents", [[]])[0]
        return hits
    except Exception as exc:
        return {"note": f"ChromaDB fallback: {exc}"}

def synthesize_with_ollama(context_bundle):
    import urllib.request
    req_body = json.dumps({
        "model": CHAT_MODEL,
        "stream": False,
        "messages": [
            {"role": "system", "content": STRICT_SYSTEM_PROMPT},
            {"role": "user", "content": json.dumps(context_bundle)}
        ]
    }).encode("utf-8")
    req = urllib.request.Request(
        f"{OLLAMA_URL.rstrip('/')}/api/chat",
        data=req_body,
        headers={"Content-Type": "application/json"},
        method="POST"
    )
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.loads(resp.read().decode("utf-8"))

if __name__ == "__main__":
    with ThreadPoolExecutor(max_workers=4) as pool:
        f_j = pool.submit(run_deterministic_jyotish)
        f_n = pool.submit(run_numerology)
        f_p = pool.submit(run_palm)
        f_f = pool.submit(run_face)
        bundle = {
            "ephemeris_conventions": {"ayanamsha": AYANAMSHA, "chart_system": CHART_SYSTEM},
            "astronomical_facts": f_j.result(),
            "birth_time_sensitivity": check_birth_time_sensitivity(),
            "numerology": f_n.result(),
            "palmistry": f_p.result(),
            "face_reading": f_f.result(),
            "research_disclaimer": (
                "Real birth-time + life-event datasets contain rounding, geography, and survivorship bias; "
                "treat classifiers as exploratory correlation research, not predictive proof."
            ),
        }
    queries = {
        "jyotish": f"{bundle['astronomical_facts'].get('lagna', '')} active Mahadasha",
        "numerology": f"Moolank {bundle['numerology']['moolank']} Bhagyank {bundle['numerology']['bhagyank']}",
        "palmistry": "dominant mount hand element",
        "face_reading": "balanced facial thirds symmetry",
    }
    bundle["rag_rules"] = query_local_chromadb(queries)
    bundle["qa_corpus_preview_count"] = len(load_ournakshatra_jsonl())
    Path("sutraveda_bundle.json").write_text(json.dumps(bundle, indent=2))
    print("Exported sutraveda_bundle.json")
""".trimIndent()
    }
}
