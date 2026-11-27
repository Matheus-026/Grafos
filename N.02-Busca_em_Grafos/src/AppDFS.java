import java.io.File;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Scanner;

public class AppDFS {

    static final int Branco = 0, Cinza = 1, Preto = 2;

    static class Frame {
        int vertice;
        int ponteiro;
        Frame(int vertice, int ponteiro) {
            this.vertice = vertice;
            this.ponteiro = ponteiro;
        }
    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        String nomeArquivo;
        int verticeConsulta;

        if (args.length >= 2) {
            nomeArquivo = args[0].trim();
            verticeConsulta = Integer.parseInt(args[1].trim());
        } else {
            System.out.print("Nome do arquivo:");
            nomeArquivo = sc.nextLine().trim();

            System.out.print("Consulta do Vertice: ");
            verticeConsulta = Integer.parseInt(sc.nextLine().trim());
        }

        Scanner arquivo = new Scanner(new File(nomeArquivo));

        int n = arquivo.nextInt();
        int m = arquivo.nextInt();

        int[] origem = new int[m];
        int[] destino = new int[m];
        for (int i = 0; i < m; i++) {
            origem[i] = arquivo.nextInt();
            destino[i] = arquivo.nextInt();
        }
        arquivo.close();
        sc.close();

        if (verticeConsulta < 1 || verticeConsulta > n) {
            System.out.println("Vertice invalido");
            return;
        }

        int[] fso = new int[n + 2];
        int[] fsd = new int[m];

        for (int i = 0; i < m; i++) {
            fso[origem[i] + 1]++;
        }
        for (int v = 1; v <= n + 1; v++) {
            fso[v] += fso[v - 1];
        }
        int[] cursor = fso.clone();
        for (int i = 0; i < m; i++) {
            int u = origem[i];
            fsd[cursor[u]++] = destino[i];
        }

        // Ordena o trecho de sucessores de CADA vertice (ordem lexicografica)
        for (int v = 1; v <= n; v++) {
            Arrays.sort(fsd, fso[v], fso[v + 1]);
        }

        // Busca em profundidade iterativa
        int[] cor = new int[n + 1];         
        int[] disc = new int[n + 1];         
        int tempo = 0;

        StringBuilder arvore = new StringBuilder();
        // Guarda na ordem lexicografica dos sucessores, a classificacao de cada aresta que sai do verticeConsulta.
        int grauSaidaConsulta = fso[verticeConsulta + 1] - fso[verticeConsulta];
        String[] classificacaoConsulta = new String[grauSaidaConsulta];

        ArrayDeque<Frame> pilha = new ArrayDeque<>();

        for (int inicio = 1; inicio <= n; inicio++) {
            if (cor[inicio] != Branco) continue;

            cor[inicio] = Cinza;
            disc[inicio] = ++tempo;
            pilha.push(new Frame(inicio, fso[inicio]));

            while (!pilha.isEmpty()) {
                Frame topo = pilha.peek();
                int u = topo.vertice;

                if (topo.ponteiro < fso[u + 1]) {
                    int idx = topo.ponteiro;
                    int v = fsd[idx];
                    topo.ponteiro++;

                    String tipo;
                    if (cor[v] == Branco) {
                        tipo = "arvore";
                        arvore.append(u).append(" -> ").append(v).append('\n');
                        cor[v] = Cinza;
                        disc[v] = ++tempo;
                        pilha.push(new Frame(v, fso[v]));
                    } else if (cor[v] == Cinza) {
                        tipo = "retorno";
                    } else if (disc[v] > disc[u]) {
                        tipo = "avanco";
                    } else {
                        tipo = "cruzada";
                    }

                    if (u == verticeConsulta) {
                        classificacaoConsulta[idx - fso[verticeConsulta]] = tipo;
                    }
                } else {
                    pilha.pop();
                    cor[u] = Preto;
                }
            }
        }

        System.out.println("\n Arestas de arvore encontradas na busca");
        System.out.print(arvore.length() == 0 ? "(nenhuma)\n" : arvore);

        System.out.println("\n Classificacao das arestas divergentes do vertice " + verticeConsulta + " ---");
        if (grauSaidaConsulta == 0) {
            System.out.println("(nenhuma aresta divergente)");
        } else {
            for (int i = 0; i < grauSaidaConsulta; i++) {
                int destinoAresta = fsd[fso[verticeConsulta] + i];
                System.out.println(verticeConsulta + " -> " + destinoAresta + "   [" + classificacaoConsulta[i] + "]");
            }
        }
    }
}