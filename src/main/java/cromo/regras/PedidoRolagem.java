package cromo.regras;

/** O que rolar: pool de d6, quantos deles são de cromo e a dificuldade em acertos. */
public record PedidoRolagem(String rotulo, int pool, int cromo, int dificuldade) {
}
