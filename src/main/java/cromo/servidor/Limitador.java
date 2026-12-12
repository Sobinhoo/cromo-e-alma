package cromo.servidor;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Supplier;

/** Conta eventos por chave numa janela deslizante (ex.: senhas erradas por IP no último minuto). */
public final class Limitador {
    private final int maximo;
    private final Duration janela;
    private final Supplier<Instant> relogio;
    private final Map<String, Deque<Instant>> eventos = new HashMap<>();
    private int chamadas;

    public Limitador(int maximo, Duration janela, Supplier<Instant> relogio) {
        this.maximo = maximo;
        this.janela = janela;
        this.relogio = relogio;
    }

    public Limitador(int maximo, Duration janela) {
        this(maximo, janela, Instant::now);
    }

    /** Conta um evento e diz se ainda cabia no limite. */
    public synchronized boolean permitir(String chave) {
        if (bloqueado(chave)) {
            return false;
        }
        registrar(chave);
        return true;
    }

    /** Só conta. */
    public synchronized void registrar(String chave) {
        Instant agora = relogio.get();
        eventos.computeIfAbsent(chave, k -> new ArrayDeque<>()).addLast(agora);
        if (++chamadas % 1000 == 0) {
            limparVelhos(agora);
        }
    }

    /** Só consulta: true quando a chave já chegou ao máximo dentro da janela. */
    public synchronized boolean bloqueado(String chave) {
        Deque<Instant> fila = eventos.get(chave);
        if (fila == null) {
            return false;
        }
        Instant limite = relogio.get().minus(janela);
        while (!fila.isEmpty() && !fila.peekFirst().isAfter(limite)) {
            fila.removeFirst();
        }
        return fila.size() >= maximo;
    }

    private void limparVelhos(Instant agora) {
        Instant limite = agora.minus(janela);
        for (Iterator<Deque<Instant>> it = eventos.values().iterator(); it.hasNext();) {
            Deque<Instant> fila = it.next();
            while (!fila.isEmpty() && !fila.peekFirst().isAfter(limite)) {
                fila.removeFirst();
            }
            if (fila.isEmpty()) {
                it.remove();
            }
        }
    }
}
