import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Scanner;

public class Dijkstra {

    static class No implements Comparable<No> {
        int vertice;
        long dist;
        int hops;
        No(int vertice, long dist, int hops) {
            this.vertice = vertice;
            this.dist = dist;
            this.hops = hops;
        }
        public int compareTo(No outro) {
            if (this.dist != outro.dist) return Long.compare(this.dist, outro.dist);
            return Integer.compare(this.hops, outro.hops);
        }
    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        String nomeArquivo;
        boolean completo = args.length >= 2 && args[1].trim().equals("completo");

        if (args.length >= 1) {
            nomeArquivo = args[0].trim();
        } else {
            System.out.println("Nome do arquivo:");
            nomeArquivo = sc.nextLine().trim();
        }
        sc.close();

        long t0 = System.nanoTime();
        Scanner arquivo = new Scanner(new File(nomeArquivo));

        int n = arquivo.nextInt();
        int m = arquivo.nextInt();

        int[] origem = new int[m];
        int[] destino = new int[m];
        int[] peso = new int[m];
        for (int i = 0; i < m; i++) {
            origem[i] = arquivo.nextInt();
            destino[i] = arquivo.nextInt();
            peso[i] = arquivo.nextInt();
        }

        int origemConsulta = arquivo.nextInt();
        int destinoConsulta = arquivo.nextInt();
        arquivo.close();

        if (origemConsulta < 1 || origemConsulta > n || destinoConsulta < 1 || destinoConsulta > n) {
            System.out.println("Vertice invalido");
            return;
        }

        long t1 = System.nanoTime();

        // Forward Star
        int[] fso = new int[n + 2];
        int[] fsd = new int[m];
        int[] fsw = new int[m];

        for (int i = 0; i < m; i++) {
            fso[origem[i] + 1]++;
        }
        for (int v = 1; v <= n + 1; v++) {
            fso[v] += fso[v - 1];
        }
        int[] cursor = fso.clone();
        for (int i = 0; i < m; i++) {
            int u = origem[i];
            int pos = cursor[u]++;
            fsd[pos] = destino[i];
            fsw[pos] = peso[i];
        }

        long t2 = System.nanoTime();

        long[] dist = new long[n + 1];
        int[] hops = new int[n + 1];
        int[] pai = new int[n + 1];
        boolean[] visitado = new boolean[n + 1];

        java.util.Arrays.fill(dist, Long.MAX_VALUE);
        java.util.Arrays.fill(hops, Integer.MAX_VALUE);
        java.util.Arrays.fill(pai, -1);

        dist[origemConsulta] = 0;
        hops[origemConsulta] = 0;

        PriorityQueue<No> fila = new PriorityQueue<>();
        fila.add(new No(origemConsulta, 0, 0));
        int processados = 0;

        while (!fila.isEmpty()) {
            No atual = fila.poll();
            int u = atual.vertice;

            if (visitado[u]) continue;
            visitado[u] = true;
            processados++;

            if (!completo && u == destinoConsulta) break;

            for (int i = fso[u]; i < fso[u + 1]; i++) {
                int v = fsd[i];
                int w = fsw[i];

                long novaDist = dist[u] + w;
                int novosHops = hops[u] + 1;

                boolean melhorPeso = novaDist < dist[v];
                boolean mesmoPesoMenosArestas = (novaDist == dist[v]) && (novosHops < hops[v]);

                if (melhorPeso || mesmoPesoMenosArestas) {
                    dist[v] = novaDist;
                    hops[v] = novosHops;
                    pai[v] = u;
                    fila.add(new No(v, novaDist, novosHops));
                }
            }
        }

        long t3 = System.nanoTime();

        // Medidas de eficiencia
        System.out.println("\n--- Medidas de eficiencia ---");
        System.out.println("n: " + n + "  m: " + m);
        System.out.println("Tempo de leitura (ms): " + (t1 - t0) / 1_000_000.0);
        System.out.println("Tempo de construcao da estrutura (ms): " + (t2 - t1) / 1_000_000.0);
        System.out.println("Tempo do Dijkstra (ms): " + (t3 - t2) / 1_000_000.0);
        System.out.println("Vertices processados: " + processados);

        // Saida
        if (dist[destinoConsulta] == Long.MAX_VALUE) {
            System.out.println("\nNao existe caminho de " + origemConsulta + " ate " + destinoConsulta);
            return;
        }

        List<Integer> caminho = new ArrayList<>();
        for (int v = destinoConsulta; v != -1; v = pai[v]) {
            caminho.add(v);
        }
        java.util.Collections.reverse(caminho);

        System.out.println("\n--- Caminho minimo de " + origemConsulta + " ate " + destinoConsulta + " ---");
        System.out.println("Peso total: " + dist[destinoConsulta]);
        System.out.println("Numero de arestas: " + hops[destinoConsulta]);

        StringBuilder sb = new StringBuilder("Vertices do caminho: ");
        for (int i = 0; i < caminho.size(); i++) {
            sb.append(caminho.get(i));
            if (i < caminho.size() - 1) sb.append(" -> ");
        }
        System.out.println(sb);
    }
}