import java.io.BufferedWriter;
import java.io.FileWriter;
import java.util.Random;

public class GrafosFluxo {
    public static void main(String[] args) throws Exception {
        String tipo = args[0];
        int n = Integer.parseInt(args[1]);
        String saida = args[2];
        long semente = args.length >= 4 ? Long.parseLong(args[3]) : 42L;

        long mLong;
        if (tipo.equals("esparso")) {
            mLong = 4L * n;
        } else if (tipo.equals("denso")) {
            mLong = (long) n * (n - 1) / 10;
        } else {
            System.err.println("Tipo invalido, use esparso ou denso");
            return;
        }
        int m = (int) mLong;
        Random rnd = new Random(semente);

        int tam = 1;
        while (tam < 2L * m) tam <<= 1;
        int bits = Integer.numberOfTrailingZeros(tam);
        long[] tab = new long[tam];

        int[] eu = new int[m];
        int[] ev = new int[m];
        int feitas = 0;
        while (feitas < m) {
            int u = 1 + rnd.nextInt(n);
            int v = 1 + rnd.nextInt(n);
            if (u == v) continue;
            long chave = (long) u * (n + 1L) + v;
            int h = (int) ((chave * 0x9E3779B97F4A7C15L) >>> (64 - bits));
            boolean repetida = false;
            while (tab[h] != 0) {
                if (tab[h] == chave) { repetida = true; break; }
                h = (h + 1) & (tam - 1);
            }
            if (repetida) continue;
            tab[h] = chave;
            eu[feitas] = u;
            ev[feitas] = v;
            feitas++;
        }

        // Lista de adjacencia de saida (CSR) e graus de entrada
        int[] ini = new int[n + 2];
        int[] grauEntrada = new int[n + 1];
        for (int i = 0; i < m; i++) {
            ini[eu[i] + 1]++;
            grauEntrada[ev[i]]++;
        }
        for (int v = 1; v <= n + 1; v++) ini[v] += ini[v - 1];
        int[] cursor = ini.clone();
        int[] dest = new int[m];
        for (int i = 0; i < m; i++) dest[cursor[eu[i]]++] = ev[i];

        int[] visto = new int[n + 1];
        int[] fila = new int[n + 1];
        int origem = -1, destino = -1;
        for (int tentativa = 1; tentativa <= 1000 && origem == -1; tentativa++) {
            int s = 1 + rnd.nextInt(n);
            int t = 1 + rnd.nextInt(n);
            if (s == t) continue;
            int a = 0, b = 0;
            fila[b++] = s;
            visto[s] = tentativa;
            boolean achou = false;
            while (a < b && !achou) {
                int u = fila[a++];
                for (int j = ini[u]; j < ini[u + 1]; j++) {
                    int v = dest[j];
                    if (visto[v] != tentativa) {
                        visto[v] = tentativa;
                        if (v == t) { achou = true; break; }
                        fila[b++] = v;
                    }
                }
            }
            if (achou) { origem = s; destino = t; }
        }
        if (origem == -1) {
            System.err.println("Nao foi possivel sortear um par origem/destino com caminho");
            return;
        }

        try (BufferedWriter w = new BufferedWriter(new FileWriter(saida), 1 << 20)) {
            w.write(n + " " + m + "\n");
            for (int i = 0; i < m; i++) {
                w.write(eu[i] + " " + ev[i] + "\n");
            }
            w.write(origem + " " + destino + "\n");
        }

        int limite = Math.min(ini[origem + 1] - ini[origem], grauEntrada[destino]);
        System.out.println(saida + "  n=" + n + " m=" + m + " origem=" + origem + " destino=" + destino
                + " limite_superior=" + limite);
    }
}
