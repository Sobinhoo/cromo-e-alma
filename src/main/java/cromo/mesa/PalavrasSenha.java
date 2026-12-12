package cromo.mesa;

import java.security.SecureRandom;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;

/** Senha de mestre gerada para a "Mesa rápida": 4 palavras comuns, fáceis de ditar e de guardar. */
public final class PalavrasSenha {
    private static final SecureRandom ALEATORIO = new SecureRandom();

    public static final List<String> LISTA = List.of(
            "abacate", "abelha", "abismo", "acaso", "adega", "afeto", "agulha", "alface", "alfinete", "algodao",
            "alicate", "almofada", "alvo", "amora", "ancora", "anel", "anjo", "antena", "anzol", "apito",
            "arame", "areia", "arpao", "arroz", "asfalto", "atalho", "aurora", "avental", "azeite", "bacia",
            "bagagem", "baleia", "balde", "bambu", "banana", "bandeira", "banho", "barco", "barril", "batata",
            "bateria", "beco", "bigode", "bispo", "bolacha", "bolha", "bolso", "bombom", "bota", "brasa",
            "brinco", "bruma", "bueiro", "buraco", "cabana", "cabide", "cacto", "cadeado", "caderno", "cafe",
            "caju", "calor", "cama", "camelo", "caneca", "canela", "canhao", "caneta", "capivara", "caqui",
            "carvao", "casaco", "caverna", "cebola", "cenoura", "cereja", "chave", "chuva", "cidade", "cigarra",
            "cinema", "cinza", "circo", "cobre", "coelho", "cofre", "coruja", "cristal", "cubo", "cupim",
            "curva", "dado", "dente", "desenho", "diamante", "disco", "dragao", "duna", "eclipse", "elefante",
            "enxada", "escada", "espelho", "esquilo", "estrela", "faca", "farol", "feijao", "ferro", "figo",
            "fivela", "flauta", "floresta", "foguete", "folha", "forno", "fronha", "fumaca", "funil", "gaiola",
            "galo", "garfo", "gaveta", "gelo", "girafa", "girassol", "goiaba", "gorila", "graxa", "grilo",
            "guarda", "gude", "harpa", "hiena", "horta", "ilha", "janela", "jarra", "jabuti", "jiboia",
            "joia", "junco", "lagoa", "lampada", "lanterna", "lapis", "leque", "limao", "linha", "lobo",
            "lontra", "macaco", "machado", "manga", "mapa", "martelo", "medalha", "melancia", "mochila", "moeda",
            "morango", "mosca", "motor", "muro", "neblina", "neve", "ninho", "noite", "novelo", "nuvem",
            "oceano", "olaria", "onda", "orvalho", "osso", "ostra", "ouro", "ovelha", "palha", "panela",
            "papel", "parafuso", "pato", "pedra", "peixe", "pena", "pepino", "pera", "peteca", "piano",
            "pimenta", "pincel", "pipa", "pirata", "pneu", "polvo", "ponte", "porta", "pulga", "quadro",
            "queijo", "radio", "raio", "ramo", "rato", "relogio", "remo", "robo", "roda", "rosa",
            "sabao", "sapato", "sapo", "seda", "selo", "serrote", "sino", "sobrado", "sombra", "sorvete",
            "tambor", "tatu", "teia", "telha", "tesoura", "tigre", "tijolo", "tinta", "toalha", "tomate",
            "torre", "trem", "trevo", "tucano", "tulipa", "vagalume", "vaso", "vela", "veludo", "vento",
            "vidro", "viola", "vulcao", "xadrez", "zebra", "zinco", "agave", "alho", "anta", "arara",
            "atum", "baia", "bico", "boia", "bule", "cabra");

    private PalavrasSenha() {
    }

    public static String gerar() {
        return gerar(ALEATORIO);
    }

    public static String gerar(Random r) {
        StringJoiner j = new StringJoiner("-");
        for (int i = 0; i < 4; i++) {
            j.add(LISTA.get(r.nextInt(LISTA.size())));
        }
        return j.toString();
    }
}
