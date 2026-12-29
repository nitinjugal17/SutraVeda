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
SutraVeda Multi-Domain Offline Orchestrator
Pipeline: OpenJyotish CLI + ank_jyotish + MediaPipe/skimage + ChromaDB RAG + Ollama
\"\"\"
import json
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

BIRTH_CLI = "$cliBirth"
FULL_NAME = "$name"
DOB = "$dob"
OLLAMA_URL = "${config.ollamaBaseUrl}"
CHAT_MODEL = "${config.ollamaChatModel}"
EMBED_MODEL = "${config.ollamaEmbedModel}"

def run_openjyotish():
    proc = subprocess.run(
        ["openjyotish", "analyze", BIRTH_CLI, "--format", "json"],
        capture_output=True, text=True, check=False
    )
    if proc.returncode == 0 and proc.stdout.strip():
        return json.loads(proc.stdout)
    return {"cli": f"openjyotish analyze '{BIRTH_CLI}'", "note": "Install openjyotish CLI"}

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
            res = col.query(query_texts=[q], n_results=3, where={"domain": domain})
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
            {"role": "system", "content": "Synthesize all four Vedic sciences strictly from the retrieved JSON and classical rules."},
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
        f_j = pool.submit(run_openjyotish)
        f_n = pool.submit(run_numerology)
        f_p = pool.submit(run_palm)
        f_f = pool.submit(run_face)
        bundle = {
            "jyotish": f_j.result(),
            "numerology": f_n.result(),
            "palmistry": f_p.result(),
            "face_reading": f_f.result(),
        }
    queries = {
        "jyotish": f"{bundle['jyotish'].get('lagna', '')} active Mahadasha",
        "numerology": f"Moolank {bundle['numerology']['moolank']} Bhagyank {bundle['numerology']['bhagyank']}",
        "palmistry": "dominant mount hand element",
        "face_reading": "balanced facial thirds symmetry",
    }
    bundle["rag_rules"] = query_local_chromadb(queries)
    Path("sutraveda_bundle.json").write_text(json.dumps(bundle, indent=2))
    print("Exported sutraveda_bundle.json")
""".trimIndent()
    }
}
