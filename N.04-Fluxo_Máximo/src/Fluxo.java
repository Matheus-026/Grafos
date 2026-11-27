import java.io.File;
import java.util.Arrays;
import java.util.Scanner;

public class Fluxo {

    static int n, m;
    static int[] ini;      
    static int[] adjE;     
    static int[] para;     
    static int[] cap;      
    static long buscas = 0; // usando long para evitar overflow em grafos grandes

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        String nomeArquivo;
        String metodo = "dinic";

        if (args.length >= 1) {
            nomeArquivo = args[0].trim();
            if (args.length >= 2) metodo = args[1].trim().toLowerCase();
        } else {
            System.out.println("Nome do arquivo:");
            nomeArquivo = sc.nextLine().trim();
            System.out.println("Metodo (dinic ou edmonds-karp, vazio = dinic):");
            String resp = sc.nextLine().trim().toLowerCase();
            if (!resp.isEmpty()) metodo = resp;
        }
        sc.close();
        
        if (!metodo.equals("dinic") && !metodo.equals("edmonds-karp")) {
            System.out.println("Metodo invalido, use dinic ou edmonds-karp");
            return;
        }

        long t0 = System.nanoTime(); // tempo de leitura
        int[] origem, destino;
        int s, t;
        try {
            Scanner arquivo = new Scanner(new File(nomeArquivo));
            n = arquivo.nextInt();
            m = arquivo.nextInt();
            origem = new int[m];
            destino = new int[m];
            for (int i = 0; i < m; i++) {
                origem[i] = arquivo.nextInt();
                destino[i] = arquivo.nextInt();
            }
            s = arquivo.nextInt();
            t = arquivo.nextInt();
            arquivo.close();
        } catch (java.util.NoSuchElementException e) {
            System.out.println("Arquivo mal formatado, faltam ou sobram valores");
            return;
        }
        long t1 = System.nanoTime();

        for (int i = 0; i < m; i++) {
            if (origem[i] < 1 || origem[i] > n || destino[i] < 1 || destino[i] > n) {
                System.out.println("Aresta invalida na posicao " + (i + 1) + " (" + origem[i] + " " + destino[i] + ")");
                return;
            }
        }
        if (s < 1 || s > n || t < 1 || t > n) {
            System.out.println("Vertice invalido");
            return;
        }
        if (s == t) {
            System.out.println("Origem e destino devem ser diferentes");
            return;
        }

        // Construcao da estrutura 
        ini = new int[n + 2];
        para = new int[2 * m];
        cap = new int[2 * m];
        adjE = new int[2 * m];

        for (int i = 0; i < m; i++) {
            ini[origem[i] + 1]++;   // aresta original sai de origem
            ini[destino[i] + 1]++;  // aresta residual sai de destino
        }
        for (int v = 1; v <= n + 1; v++) ini[v] += ini[v - 1];
        int[] cursor = ini.clone();
        for (int i = 0; i < m; i++) {
            int u = origem[i], v = destino[i];
            para[2 * i] = v;
            cap[2 * i] = 1;
            para[2 * i + 1] = u;
            cap[2 * i + 1] = 0;
            adjE[cursor[u]++] = 2 * i;
            adjE[cursor[v]++] = 2 * i + 1;
        }
        long t2 = System.nanoTime();

        // Fluxo maximo
        int k = metodo.equals("dinic") ? dinic(s, t) : edmondsKarp(s, t);
        long t3 = System.nanoTime();

        System.out.println("Metodo: " + (metodo.equals("dinic") ? "Dinic" : "Edmonds-Karp"));
        System.out.println("Vertices: " + n + "  Arestas: " + m);
        System.out.println("Tempo de leitura (ms): " + (t1 - t0) / 1e6);
        System.out.println("Tempo de construcao da estrutura (ms): " + (t2 - t1) / 1e6);
        System.out.println("Tempo do fluxo (ms): " + (t3 - t2) / 1e6);
        System.out.println("Buscas BFS: " + buscas);
        System.out.println("\n Caminhos disjuntos em arestas de " + s + " ate " + t + ":");
        System.out.println("Quantidade de caminhos: " + k);

        if (k > 0) {
            System.out.print(extraiCaminhos(s, t, k));
        }
    }

    // Edmonds-Karp
    static int edmondsKarp(int s, int t) {
        int[] fila = new int[n + 1];
        int[] arestaPai = new int[n + 1];
        int[] marca = new int[n + 1]; // marcacao da busca, para evita limpar o vetor
        int fluxo = 0;

        while (true) {
            buscas++;
            int carimbo = (int) buscas;
            int ini_ = 0, fim = 0;
            fila[fim++] = s;
            marca[s] = carimbo;
            boolean achou = false;

            while (ini_ < fim && !achou) {
                int u = fila[ini_++];
                for (int j = ini[u]; j < ini[u + 1]; j++) {
                    int e = adjE[j];
                    int v = para[e];
                    if (cap[e] > 0 && marca[v] != carimbo) {
                        marca[v] = carimbo;
                        arestaPai[v] = e;
                        if (v == t) { achou = true; break; }
                        fila[fim++] = v;
                    }
                }
            }
            if (!achou) break;

            int v = t;
            while (v != s) {
                int e = arestaPai[v];
                cap[e]--;
                cap[e ^ 1]++;
                v = para[e ^ 1];
            }
            fluxo++;
        }
        return fluxo;
    }

    // Dinic
    static int dinic(int s, int t) {
        int[] nivel = new int[n + 1];
        int[] fila = new int[n + 1];
        int[] ponteiro = new int[n + 1];
        int[] pilha = new int[n + 1];
        int fluxo = 0;

        while (true) {
            buscas++; // BFS, grafo de niveis
            Arrays.fill(nivel, -1);
            int ini_ = 0, fim = 0;
            fila[fim++] = s;
            nivel[s] = 0;
            while (ini_ < fim && nivel[t] == -1) {
                int u = fila[ini_++];
                for (int j = ini[u]; j < ini[u + 1]; j++) {
                    int e = adjE[j];
                    int v = para[e];
                    if (cap[e] > 0 && nivel[v] == -1) {
                        nivel[v] = nivel[u] + 1;
                        fila[fim++] = v;
                    }
                }
            }
            if (nivel[t] == -1) break;

            // DFS iterativa
            System.arraycopy(ini, 0, ponteiro, 0, n + 1);
            int topo = 0;
            int u = s;
            while (true) {
                if (u == t) {
                    for (int i = 0; i < topo; i++) {
                        int e = pilha[i];
                        cap[e]--;
                        cap[e ^ 1]++;
                    }
                    fluxo++;
                    topo = 0;
                    u = s;
                    continue;
                }
                boolean avancou = false;
                while (ponteiro[u] < ini[u + 1]) {
                    int e = adjE[ponteiro[u]];
                    int v = para[e];
                    if (cap[e] > 0 && nivel[v] == nivel[u] + 1) {
                        pilha[topo++] = e;
                        u = v;
                        avancou = true;
                        break;
                    }
                    ponteiro[u]++;
                }
                if (!avancou) {
                    if (u == s) break;         
                    int e = pilha[--topo];      
                    u = para[e ^ 1];
                    ponteiro[u]++;             
                }
            }
        }
        return fluxo;
    }

    // Decomposicao do fluxo em caminhos
    static String extraiCaminhos(int s, int t, int k) { // lista de arestas com fluxo por vertice de origem
        int[] iniF = new int[n + 2];
        for (int i = 0; i < m; i++) {
            if (cap[2 * i] == 0) iniF[para[2 * i + 1] + 1]++;
        }
        for (int v = 1; v <= n + 1; v++) iniF[v] += iniF[v - 1];
        int[] destF = new int[iniF[n + 1]];
        int[] cur = iniF.clone();
        for (int i = 0; i < m; i++) {
            if (cap[2 * i] == 0) destF[cur[para[2 * i + 1]]++] = para[2 * i];
        }
        int[] prox = iniF.clone(); // proxima aresta com fluxo nao consumida de cada vertice

        int[] caminho = new int[n + 1];
        int[] posicao = new int[n + 1];
        Arrays.fill(posicao, -1);

        StringBuilder sb = new StringBuilder();
        for (int c = 1; c <= k; c++) {
            int tam = 0;
            caminho[tam] = s;
            posicao[s] = tam++;
            int u = s;
            while (u != t) {
                int v = destF[prox[u]++];
                if (posicao[v] != -1) {
                    int p = posicao[v]; // ciclo, volta o caminho ate a primeira ocorrencia de v
                    for (int i = p + 1; i < tam; i++) posicao[caminho[i]] = -1;
                    tam = p + 1;
                } else {
                    caminho[tam] = v;
                    posicao[v] = tam++;
                }
                u = v;
            }
            sb.append("Caminho ").append(c).append(" (").append(tam - 1).append(" arestas), ");
            for (int i = 0; i < tam; i++) {
                sb.append(caminho[i]);
                if (i < tam - 1) sb.append(" -> ");
                posicao[caminho[i]] = -1;
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}