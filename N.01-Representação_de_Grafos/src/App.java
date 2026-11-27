import java.io.File;
import java.util.Scanner;

public class App {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        String nomeArquivo;
        int vertice;
 
        if(args.length >= 2){
            nomeArquivo = args[0]; // PARA UTILIZAR: java App <arquivo> <vertice>
            vertice = Integer.parseInt(args[1]);
        }else{
            System.out.println("Nome do arquivo:");
            nomeArquivo = sc.nextLine();
 
            System.out.println("Consulta do Vertice: ");
            vertice = Integer.parseInt(sc.nextLine());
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

        if (vertice < 1 || vertice > n) {
            System.out.println("Vertice invalido");
            return;
        }

        //Forward Star (sucessores)
        int[] fso = new int[n + 2];
        int[] fsd = new int[m];

        for (int i = 0; i < m; i++) {
            fso[origem[i] + 1]++;
        }
        for (int v = 1; v <= n + 1; v++) {
            fso[v] += fso[v - 1];
        }

        int[] curso = fso.clone();
        for (int i = 0; i < m; i++) {
            int u = origem[i];
            fsd[curso[u]++] = destino[i];
        }

        //Reverse Star (predecessores)
        int[] rso = new int[n + 2];
        int[] rsd = new int[m];

        for (int i = 0; i < m; i++) {
            rso[destino[i] + 1]++;
        }
        for (int v = 1; v <= n + 1; v++) {
            rso[v] += rso[v - 1];
        }

        int[] cursor = rso.clone();
        for (int i = 0; i < m; i++) {
            int v = destino[i];
            rsd[cursor[v]++] = origem[i];
        }

        //Consultas para o vertice informado
        int grauSaida = fso[vertice + 1] - fso[vertice];
        int grauEntrada = rso[vertice + 1] - rso[vertice];

        StringBuilder sb = new StringBuilder();
        sb.append("\n--- Vertice ").append(vertice).append(" ---\n");
        sb.append("Grau de saida: ").append(grauSaida).append('\n');
        sb.append("Grau de entrada: ").append(grauEntrada).append('\n');

        sb.append("Sucessores: ");
        if (grauSaida == 0) {
            sb.append("(nenhum)");
        } else {
            for (int i = fso[vertice]; i < fso[vertice + 1]; i++) {
                sb.append(fsd[i]).append(' ');
            }
        }
        sb.append('\n');

        sb.append("Predecessores: ");
        if (grauEntrada == 0) {
            sb.append("(nenhum)");
        } else {
            for (int i = rso[vertice]; i < rso[vertice + 1]; i++) {
                sb.append(rsd[i]).append(' ');
            }
        }
        sb.append('\n');
        System.out.print(sb);
    }
}