package cromo.servidor;

import cromo.mesa.AcaoNegada;
import cromo.mesa.Acoes;
import cromo.mesa.Jogador;
import cromo.mesa.Mesa;
import cromo.regras.Catalogo;
import cromo.regras.Dados;
import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/** Guarda as mesas abertas, aplica ações, salva com atraso e avisa quem está ouvindo. */
public final class GerenciadorMesas {
    static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom ALEATORIO = new SecureRandom();
    static final int MAXIMO_MESAS = 300;

    private final Limitador limiteCriacao = new Limitador(10, java.time.Duration.ofHours(1));
    private final Limitador limiteSenha = new Limitador(5, java.time.Duration.ofMinutes(1));

    private final Armazem persistencia;
    private volatile boolean carregado;
    private final Catalogo catalogo;
    private final Dados dados;
    private final Map<String, Mesa> mesas = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> salvamentos = new ConcurrentHashMap<>();
    private final List<BiConsumer<Mesa, Long>> ouvintes = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService agenda = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "salvamento-de-mesas");
        t.setDaemon(true);
        return t;
    });

    public GerenciadorMesas(Armazem persistencia, Catalogo catalogo, Dados dados) {
        this.persistencia = persistencia;
        this.catalogo = catalogo;
        this.dados = dados;
        if (!tentarCarregarAgora()) {
            agenda.scheduleWithFixedDelay(() -> {
                if (!carregado) {
                    tentarCarregarAgora();
                }
            }, 10, 10, TimeUnit.SECONDS);
        }
    }

    /** Uma tentativa de ler as mesas guardadas. Sem ela, o servidor não cria nem abre mesas. */
    synchronized boolean tentarCarregarAgora() {
        if (carregado) {
            return true;
        }
        try {
            for (Mesa m : persistencia.carregarTodas()) {
                mesas.putIfAbsent(m.codigo, m);
            }
            carregado = true;
            return true;
        } catch (RuntimeException e) {
            System.err.println("Aviso: não consegui ler as mesas guardadas (" + e.getMessage() + "); tento de novo em 10 s.");
            return false;
        }
    }

    public boolean carregado() {
        return carregado;
    }

    private void exigirCarregado() {
        if (!carregado) {
            throw new IndisponivelException();
        }
    }

    public Catalogo catalogo() {
        return catalogo;
    }

    public int quantidade() {
        return mesas.size();
    }

    public Mesa criar(String nome, String senha) {
        return criar(nome, senha, null);
    }

    /** Cria uma mesa; limita a 10 por hora por IP (ip null = uso interno, sem limite) e a 300 no servidor. */
    public synchronized Mesa criar(String nome, String senha, String ip) {
        exigirCarregado();
        if (mesas.size() >= MAXIMO_MESAS) {
            throw new AcaoNegada("Limite de mesas deste servidor atingido");
        }
        if (senha == null || senha.isBlank()) {
            throw new AcaoNegada("Defina uma senha de mestre");
        }
        if (ip != null && !limiteCriacao.permitir(ip)) {
            throw new LimiteException("Muitas mesas criadas daqui. Espere uma hora.");
        }
        String codigo;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(ALFABETO.charAt(ALEATORIO.nextInt(ALFABETO.length())));
            }
            codigo = sb.toString();
        } while (mesas.containsKey(codigo));
        Mesa m = new Mesa(codigo, nome, senha);
        mesas.put(codigo, m);
        persistencia.salvar(m);
        return m;
    }

    public Optional<Mesa> obter(String codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(mesas.get(codigo.strip().toUpperCase(Locale.ROOT)));
    }

    private Mesa exigir(String codigo) {
        return obter(codigo).orElseThrow(() -> new AcaoNegada("Mesa não encontrada"));
    }

    public Jogador entrar(String codigo, String nome, String token, String senha) {
        return entrar(codigo, nome, token, senha, null);
    }

    /** Entra na mesa; com senha de mestre, 5 erros por minuto por IP e mesa bloqueiam novas tentativas. */
    public Jogador entrar(String codigo, String nome, String token, String senha, String ip) {
        exigirCarregado();
        Mesa m = exigir(codigo);
        boolean comSenha = ip != null && senha != null && !senha.isEmpty();
        String chave = ip + "|" + m.codigo;
        if (comSenha && limiteSenha.bloqueado(chave)) {
            throw new LimiteException("Muitas tentativas. Espere um minuto.");
        }
        Jogador j;
        try {
            j = m.entrar(nome, token, senha);
        } catch (AcaoNegada e) {
            if (comSenha) {
                limiteSenha.registrar(chave);
            }
            throw e;
        }
        agendarSalvamento(m);
        avisar(m);
        return j;
    }

    public Jogador jogadorPorToken(String codigo, String token) {
        Mesa m = exigir(codigo);
        synchronized (m) {
            Jogador j = m.porToken(token);
            if (j == null) {
                throw new AcaoNegada("Token inválido para esta mesa");
            }
            return j;
        }
    }

    public void aplicar(String codigo, String token, Map<String, Object> acao) {
        Mesa m = exigir(codigo);
        Jogador j = jogadorPorToken(codigo, token);
        Acoes.aplicar(m, j.id(), acao, dados, catalogo);
        agendarSalvamento(m);
        avisar(m);
    }

    public void aoMudar(BiConsumer<Mesa, Long> ouvinte) {
        ouvintes.add(ouvinte);
    }

    private void avisar(Mesa m) {
        long versao;
        synchronized (m) {
            versao = m.versao;
        }
        for (BiConsumer<Mesa, Long> o : ouvintes) {
            try {
                o.accept(m, versao);
            } catch (RuntimeException e) {
                System.err.println("Aviso: ouvinte falhou: " + e.getMessage());
            }
        }
    }

    private void agendarSalvamento(Mesa m) {
        salvamentos.compute(m.codigo, (k, antigo) -> {
            if (antigo != null && !antigo.isDone() && antigo.getDelay(TimeUnit.MILLISECONDS) > 0) {
                return antigo;
            }
            return agenda.schedule(() -> salvarComAviso(m), 1, TimeUnit.SECONDS);
        });
    }

    private void salvarComAviso(Mesa m) {
        try {
            persistencia.salvar(m);
        } catch (RuntimeException e) {
            System.err.println("Aviso: " + e.getMessage());
        }
    }

    public void salvarTudo() {
        for (Mesa m : mesas.values()) {
            salvarComAviso(m);
        }
    }

    public void fechar() {
        agenda.shutdownNow();
        salvarTudo();
    }
}
