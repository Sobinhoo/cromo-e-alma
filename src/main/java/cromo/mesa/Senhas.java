package cromo.mesa;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash da senha de mestre: PBKDF2-HMAC-SHA256. Também confere o formato da v1 (SHA-256 com sal). */
public final class Senhas {
    static final int ITERACOES = 120_000;
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private Senhas() {
    }

    public static String gerarHash(String senha) {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        return "pbkdf2$" + ITERACOES + "$" + HEX.formatHex(sal) + "$" + HEX.formatHex(pbkdf2(senha, sal, ITERACOES));
    }

    public static boolean ehLegado(String guardado) {
        return guardado != null && !guardado.startsWith("pbkdf2$");
    }

    public static boolean conferir(String guardado, String salLegado, String senha) {
        if (guardado == null || guardado.isEmpty() || senha == null) {
            return false;
        }
        byte[] esperado;
        byte[] calculado;
        if (ehLegado(guardado)) {
            esperado = guardado.getBytes(StandardCharsets.UTF_8);
            calculado = legado(salLegado == null ? "" : salLegado, senha).getBytes(StandardCharsets.UTF_8);
        } else {
            String[] p = guardado.split("\\$");
            if (p.length != 4) {
                return false;
            }
            int iter;
            try {
                iter = Integer.parseInt(p[1]);
            } catch (NumberFormatException e) {
                return false;
            }
            if (iter < 1 || iter > 10_000_000) {
                return false;
            }
            esperado = HEX.parseHex(p[3]);
            calculado = pbkdf2(senha, HEX.parseHex(p[2]), iter);
        }
        return MessageDigest.isEqual(esperado, calculado);
    }

    static String legado(String sal, String senha) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HEX.formatHex(md.digest((sal + senha).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] pbkdf2(String senha, byte[] sal, int iteracoes) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), sal, iteracoes, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }
}
