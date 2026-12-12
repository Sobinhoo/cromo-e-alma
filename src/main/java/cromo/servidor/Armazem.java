package cromo.servidor;

import cromo.mesa.Mesa;
import java.util.List;

/** Onde as mesas ficam guardadas: arquivos (em casa) ou Supabase (na nuvem). */
public interface Armazem {
    void salvar(Mesa m);

    /** Lê todas as mesas guardadas; lança RuntimeException se a fonte estiver fora do ar. */
    List<Mesa> carregarTodas();

    /** Texto para o log, sem segredos. */
    String descricao();
}
