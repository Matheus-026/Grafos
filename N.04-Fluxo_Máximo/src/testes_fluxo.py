import json
import os
import re
import statistics
import subprocess
import sys

PASTA = os.path.dirname(os.path.abspath(__file__))
TESTES = os.path.join(PASTA, "testes")

args = [a for a in sys.argv[1:] if not a.startswith("--")]
RAPIDO = "--rapido" in sys.argv
CLASSE = args[0] if args else "AppFluxo"
GERADOR = args[1] if len(args) > 1 else "GeraGrafosFluxo"

if RAPIDO:
    REPETICOES = 1
    CASOS = [("esparso", [1000, 5000]), ("denso", [100, 200])]
else:
    REPETICOES = 5
    CASOS = [
        ("esparso", [1000, 10000, 100000, 1000000]),
        ("denso", [100, 500, 1000, 2000]),
    ]
METODOS = ["dinic", "ek"]
NOME_NO_PROGRAMA = {"dinic": "dinic", "ek": "edmonds-karp"}


def numero(saida, rotulo):
    m = re.search(re.escape(rotulo) + r"\s*([0-9.eE+-]+)", saida)
    return float(m.group(1)) if m else None


def roda(arquivo, metodo):
    env = dict(os.environ)
    env["JAVA_TOOL_OPTIONS"] = ""
    r = subprocess.run(
        ["java", "-cp", PASTA, CLASSE, arquivo, NOME_NO_PROGRAMA[metodo]],
        input="", capture_output=True, text=True, env=env, timeout=1800,
    )
    s = r.stdout
    if "Quantidade de caminhos:" not in s:
        raise RuntimeError("Saida inesperada de %s %s\n%s\n%s" % (arquivo, metodo, s[:500], r.stderr[:500]))
    res = {
        "leitura": numero(s, "Tempo de leitura (ms):"),
        "construcao": numero(s, "Tempo de construcao da estrutura (ms):"),
        "fluxo": numero(s, "Tempo do fluxo (ms):"),
        "buscas": int(numero(s, "Buscas BFS:")),
        "k": int(numero(s, "Quantidade de caminhos:")),
        "caminhos": [],
    }
    for linha in s.splitlines():
        if linha.startswith("Caminho "):
            res["caminhos"].append([int(x) for x in linha.split(", ", 1)[1].split(" -> ")])
    return res


def gera(tipo, n, arquivo, semente):
    env = dict(os.environ)
    env["JAVA_TOOL_OPTIONS"] = ""
    r = subprocess.run(["java", "-Xmx2g", "-cp", PASTA, GERADOR, tipo, str(n), arquivo, str(semente)],
                       capture_output=True, text=True, env=env)
    if r.returncode != 0:
        raise RuntimeError(r.stderr)
    return r.stdout.strip()


os.makedirs(TESTES, exist_ok=True)
resultados = []
semente = 2026
for tipo, tamanhos in CASOS:
    for n in tamanhos:
        semente += 1
        arq = os.path.join(TESTES, "fluxo_%s_%d.txt" % (tipo, n))
        if not os.path.exists(arq):
            print(gera(tipo, n, arq, semente), flush=True)
        with open(arq) as f:
            n_, m_ = map(int, f.readline().split())
            ultima = None
            for ultima in f:
                pass
        s_, t_ = map(int, ultima.split())

        item = {"tipo": tipo, "n": n_, "m": m_, "origem": s_, "destino": t_, "metodos": {}}
        for met in METODOS:
            execs = [roda(arq, met) for _ in range(REPETICOES)]
            ks = {e["k"] for e in execs}
            assert len(ks) == 1, "repeticoes divergentes"
            item["metodos"][met] = {
                "k": execs[0]["k"],
                "buscas": execs[0]["buscas"],
                "leitura_ms": statistics.median(e["leitura"] for e in execs),
                "construcao_ms": statistics.median(e["construcao"] for e in execs),
                "fluxo_ms": statistics.median(e["fluxo"] for e in execs),
                "fluxo_min_ms": min(e["fluxo"] for e in execs),
                "fluxo_max_ms": max(e["fluxo"] for e in execs),
                "caminhos": execs[0]["caminhos"],
            }
        ks = {met: item["metodos"][met]["k"] for met in METODOS}
        assert len(set(ks.values())) == 1, "metodos divergem em %s %d, %s" % (tipo, n, ks)
        item["k"] = ks["dinic"]
        resultados.append(item)
        d, e = item["metodos"]["dinic"], item["metodos"]["ek"]
        print("%s n=%d m=%d k=%d | dinic fluxo=%.2f ms (%d BFS) | ek fluxo=%.2f ms (%d BFS) | leitura=%.1f ms"
              % (tipo, n_, m_, item["k"], d["fluxo_ms"], d["buscas"], e["fluxo_ms"], e["buscas"], d["leitura_ms"]),
              flush=True)

with open(os.path.join(PASTA, "resultados_fluxo.json"), "w") as f:
    json.dump(resultados, f)
print("OK")