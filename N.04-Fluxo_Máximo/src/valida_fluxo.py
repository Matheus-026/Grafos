import json
import os
import sys
from collections import defaultdict, deque

import numpy as np

PASTA = os.path.dirname(os.path.abspath(__file__))
TESTES = os.path.join(PASTA, "testes")

try:
    from scipy.sparse import csr_matrix
    from scipy.sparse.csgraph import maximum_flow
    TEM_SCIPY = True
except Exception:
    TEM_SCIPY = False

resultados = json.load(open(os.path.join(PASTA, "resultados_fluxo.json")))
todos_ok = True
saida = []


def le_grafo(caminho):
    with open(caminho) as f:
        dados = np.fromstring(f.read(), dtype=np.int64, sep=" ")
    n, m = int(dados[0]), int(dados[1])
    if len(dados) != 4 + 2 * m:
        raise ValueError("arquivo com quantidade de valores inesperada")
    arestas = dados[2:2 + 2 * m].reshape(m, 2)
    return n, m, arestas[:, 0], arestas[:, 1], int(dados[2 + 2 * m]), int(dados[3 + 2 * m])


for r in resultados:
    nome = "fluxo_%s_%d.txt" % (r["tipo"], r["n"])
    n, m, eu, ev, s, t = le_grafo(os.path.join(TESTES, nome))
    base = n + 1
    erros = []

    if (n, m) != (r["n"], r["m"]):
        erros.append("cabecalho diferente do JSON")
    if (s, t) != (r["origem"], r["destino"]):
        erros.append("origem/destino diferentes do JSON")

    chaves = eu * base + ev
    ordem = np.argsort(chaves, kind="stable")
    sc = chaves[ordem]
    if len(np.unique(sc)) != m:
        erros.append("grafo com arestas repetidas")
    if np.any(eu == ev):
        erros.append("grafo com lacos")
    su = sc // base
    sv = sc % base

    grau_saida_s = int(np.sum(eu == s))
    grau_entrada_t = int(np.sum(ev == t))
    limite = min(grau_saida_s, grau_entrada_t)

    ref = None
    if TEM_SCIPY:
        g = csr_matrix((np.ones(m, dtype=np.int32), (eu, ev)), shape=(base, base))
        ref = int(maximum_flow(g, s, t).flow_value)

    # inicio de cada vertice na lista de arestas ordenada
    cont = np.bincount(su, minlength=base + 1)
    inicio = np.zeros(base + 2, dtype=np.int64)
    np.cumsum(cont, out=inicio[1:base + 2])
    inicio_l = inicio.tolist()
    sv_l = sv.tolist()

    item = {"tipo": r["tipo"], "n": n, "m": m, "origem": s, "destino": t,
            "limite_superior": limite, "referencia_scipy": ref, "metodos": {}}

    for met, dados in r["metodos"].items():
        caminhos = dados["caminhos"]
        k = dados["k"]
        e_met = []
        if len(caminhos) != k:
            e_met.append("k diferente da quantidade de caminhos listados")

        usadas = []
        for c in caminhos:
            if c[0] != s or c[-1] != t:
                e_met.append("caminho nao liga origem a destino")
            if len(set(c)) != len(c):
                e_met.append("caminho repete vertice")
            ck = np.array(c[:-1], dtype=np.int64) * base + np.array(c[1:], dtype=np.int64)
            pos = np.searchsorted(sc, ck)
            pos[pos >= m] = m - 1
            if not np.all(sc[pos] == ck):
                e_met.append("caminho usa aresta inexistente")
            usadas.extend(pos.tolist())
        if len(usadas) != len(set(usadas)):
            e_met.append("aresta usada em mais de um caminho")

        # rede residual a partir do fluxo formado pelos caminhos
        usada = bytearray(m)
        reversa = defaultdict(list)
        for p in set(usadas):
            usada[p] = 1
            reversa[sv_l[p]].append(int(su[p]))
        visto = bytearray(base + 1)
        visto[s] = 1
        fila = deque([s])
        while fila:
            u = fila.popleft()
            for j in range(inicio_l[u], inicio_l[u + 1]):
                if not usada[j]:
                    v = sv_l[j]
                    if not visto[v]:
                        visto[v] = 1
                        fila.append(v)
            for v in reversa.get(u, ()):
                if not visto[v]:
                    visto[v] = 1
                    fila.append(v)
        corte = None
        if visto[t]:
            e_met.append("destino alcancavel na rede residual, existe caminho de aumento")
        else:
            em_s = np.frombuffer(bytes(visto), dtype=np.uint8).astype(bool)
            cruza = em_s[su] & ~em_s[sv]
            corte = int(cruza.sum())
            if corte != k:
                e_met.append("corte de tamanho %d diferente de k=%d" % (corte, k))
            if not np.all(np.frombuffer(bytes(usada), dtype=np.uint8)[cruza] == 1):
                e_met.append("aresta do corte nao saturada")
        if k > limite:
            e_met.append("k acima do limite superior")
        if ref is not None and k != ref:
            e_met.append("k diferente da referencia scipy (%d)" % ref)

        tams = [len(c) - 1 for c in caminhos]
        item["metodos"][met] = {
            "k": k, "corte_minimo": corte, "ok": not e_met,
            "arestas_por_caminho_media": (sum(tams) / len(tams)) if tams else 0,
            "arestas_por_caminho_max": max(tams) if tams else 0,
            "arestas_por_caminho_min": min(tams) if tams else 0,
        }
        erros += ["%s, %s" % (met, x) for x in sorted(set(e_met))]

    ks = {d["k"] for d in r["metodos"].values()}
    if len(ks) != 1:
        erros.append("metodos com k diferentes")

    item["ok"] = not erros
    item["erros"] = erros
    todos_ok = todos_ok and item["ok"]
    saida.append(item)
    ks_txt = "k=%d" % r["k"]
    print("%-8s n=%-8d m=%-8d %s | limite=%d | scipy=%s | corte=%s | %s"
          % (r["tipo"], n, m, ks_txt, limite, ref if ref is not None else "n/d",
             {m_: d["corte_minimo"] for m_, d in item["metodos"].items()},
             "OK" if item["ok"] else "FALHA " + "; ".join(erros)), flush=True)

json.dump(saida, open(os.path.join(PASTA, "validacao_fluxo.json"), "w"))
if not TEM_SCIPY:
    print("Aviso, scipy nao instalado, a comparacao com a referencia foi pulada")
print("TODOS OK" if todos_ok else "HA DIVERGENCIAS")
sys.exit(0 if todos_ok else 1)
