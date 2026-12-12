package cromo;

import cromo.regras.Catalogo;
import cromo.regras.DadosAleatorios;
import cromo.servidor.GerenciadorMesas;
import cromo.servidor.Armazem;
import cromo.servidor.ArmazemArquivos;
import cromo.servidor.ArmazemSupabase;
import cromo.servidor.Servidor;
import java.io.PrintStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Ponto de entrada: java -jar cromo-e-alma.jar [--porta 7077] [--dados dados] */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        int porta = 7077;
        String dados = "dados";
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals("--porta")) {
                porta = Integer.parseInt(args[i + 1]);
            } else if (args[i].equals("--dados")) {
                dados = args[i + 1];
            }
        }
        out.println("==================================================================");
        out.println(" CROMO & ALMA — RPG fan-made, NÃO OFICIAL e sem fins comerciais.");
        out.println(" Inspirado no universo de Cyberpunk 2077. Não é afiliado à CD PROJEKT");
        out.println(" RED nem à R. Talsorian Games. Todas as regras são originais.");
        out.println("==================================================================");
        Catalogo catalogo = Catalogo.carregar();
        Map<String, String> ambiente = System.getenv();
        porta = escolherPorta(ambiente, porta);
        Armazem armazem = escolherArmazem(ambiente, dados);
        boolean emCasa = armazem instanceof ArmazemArquivos;
        out.println("Mesas guardadas em: " + armazem.descricao());
        GerenciadorMesas g = new GerenciadorMesas(armazem, catalogo, new DadosAleatorios());
        Servidor s = new Servidor(porta, g, catalogo);
        s.iniciar();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            out.println("Salvando as mesas...");
            s.parar();
            g.fechar();
        }));
        out.println("Mesas carregadas: " + g.quantidade());
        out.println("Cromo & Alma no ar na porta " + s.portaReal() + ".");
        if (!emCasa) {
            return;
        }
        out.println("Abra no navegador: http://localhost:" + s.portaReal());
        for (String ip : ipsLocais()) {
            out.println("  Na mesma rede (Wi-Fi/cabo): http://" + ip + ":" + s.portaReal());
        }
        out.println("Para amigos fora da sua rede: instale o Tailscale (tailscale.com) em todos os PCs");
        out.println("e passe o endereço 100.x.y.z do seu PC com a porta " + s.portaReal() + ".");
        out.println("Para desligar, feche esta janela ou aperte Ctrl+C.");
    }

    /** Com SUPABASE_URL e SUPABASE_SERVICE_KEY, guarda no Supabase; sem elas, em arquivos. */
    static Armazem escolherArmazem(Map<String, String> ambiente, String pastaDados) {
        String url = ambiente.getOrDefault("SUPABASE_URL", "").strip();
        String chave = ambiente.getOrDefault("SUPABASE_SERVICE_KEY", "").strip();
        if (!url.isEmpty() && !chave.isEmpty()) {
            return ArmazemSupabase.real(url, chave);
        }
        return new ArmazemArquivos(Path.of(pastaDados, "mesas"));
    }

    /** A nuvem (Render) diz a porta em PORT. */
    static int escolherPorta(Map<String, String> ambiente, int portaArgs) {
        try {
            int p = Integer.parseInt(ambiente.getOrDefault("PORT", "").strip());
            return p > 0 && p < 65536 ? p : portaArgs;
        } catch (NumberFormatException e) {
            return portaArgs;
        }
    }

    static List<String> ipsLocais() {
        List<String> ips = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) {
                    continue;
                }
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address) {
                        ips.add(a.getHostAddress());
                    }
                }
            }
        } catch (SocketException e) {
            // sem lista de IPs, segue
        }
        return ips;
    }
}
