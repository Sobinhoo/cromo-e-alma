package cromo.servidor;

import cromo.json.Json;
import cromo.mesa.Mesa;
import cromo.mesa.Visao;
import cromo.regras.Catalogo;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Conexões de tempo real (Server-Sent Events), agrupadas por mesa. */
public final class CanaisSse {
    private static final String FIM = "\u0000fim";
    static final long PING_MS = 15_000;
    static final long AGRUPAR_MS = 50;

    private final Catalogo catalogo;
    private final Map<String, Set<Canal>> porMesa = new ConcurrentHashMap<>();
    private final Set<String> agendadas = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService agenda = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sse-agrupador");
        t.setDaemon(true);
        return t;
    });

    final class Canal {
        final Mesa mesa;
        final String jogadorId;
        final BlockingQueue<String> fila = new LinkedBlockingQueue<>();

        Canal(Mesa mesa, String jogadorId) {
            this.mesa = mesa;
            this.jogadorId = jogadorId;
        }

        void enviarVisao() {
            fila.offer(Json.escrever(Visao.para(mesa, jogadorId, catalogo)));
        }
    }

    public CanaisSse(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    /** Agenda o envio da visão nova para todos da mesa, juntando mudanças dentro de 50 ms. */
    public void notificar(Mesa mesa) {
        if (agendadas.add(mesa.codigo)) {
            agenda.schedule(() -> {
                agendadas.remove(mesa.codigo);
                for (Canal c : porMesa.getOrDefault(mesa.codigo, Set.of())) {
                    c.enviarVisao();
                }
            }, AGRUPAR_MS, TimeUnit.MILLISECONDS);
        }
    }

    /** Segura a conexão: manda a visão atual, depois cada mudança e um ping a cada 15 s. Bloqueia até fechar. */
    public void atender(Mesa mesa, String jogadorId, OutputStream saida) {
        Canal canal = new Canal(mesa, jogadorId);
        porMesa.computeIfAbsent(mesa.codigo, k -> ConcurrentHashMap.newKeySet()).add(canal);
        try {
            canal.enviarVisao();
            while (true) {
                String msg = canal.fila.poll(PING_MS, TimeUnit.MILLISECONDS);
                if (FIM.equals(msg)) {
                    return;
                }
                String bloco = msg == null ? ": ping\n\n" : "data: " + msg + "\n\n";
                saida.write(bloco.getBytes(StandardCharsets.UTF_8));
                saida.flush();
            }
        } catch (IOException | InterruptedException e) {
            // navegador fechou a aba ou o servidor está parando
        } finally {
            Set<Canal> s = porMesa.get(mesa.codigo);
            if (s != null) {
                s.remove(canal);
            }
            try {
                saida.close();
            } catch (IOException ignorado) {
                // já fechado
            }
        }
    }

    public int conectados(String codigo) {
        return porMesa.getOrDefault(codigo, Set.of()).size();
    }

    public void fechar() {
        agenda.shutdownNow();
        for (Set<Canal> s : porMesa.values()) {
            for (Canal c : s) {
                c.fila.offer(FIM);
            }
        }
    }
}
