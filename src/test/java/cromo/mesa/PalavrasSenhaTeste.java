package cromo.mesa;

import cromo.Afirmar;
import cromo.Teste;
import java.util.HashSet;
import java.util.Random;

public final class PalavrasSenhaTeste {
    @Teste
    static void testeQuatroPalavrasDaLista() {
        Afirmar.igual(256, PalavrasSenha.LISTA.size(), "256 palavras");
        Afirmar.igual(256, new HashSet<>(PalavrasSenha.LISTA).size(), "sem repetir");
        for (String p : PalavrasSenha.LISTA) {
            Afirmar.verdade(p.matches("[a-z]{4,8}"), "palavra simples: " + p);
        }
        String s = PalavrasSenha.gerar(new Random(42));
        String[] partes = s.split("-");
        Afirmar.igual(4, partes.length, "4 partes: " + s);
        for (String p : partes) {
            Afirmar.verdade(PalavrasSenha.LISTA.contains(p), "da lista: " + p);
        }
    }
}
