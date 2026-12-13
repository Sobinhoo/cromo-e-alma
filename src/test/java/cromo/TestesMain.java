package cromo;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Executor de testes próprio: roda todo método {@link Teste} das classes listadas. */
public final class TestesMain {
    private static final Class<?>[] CLASSES = {
        cromo.json.JsonTeste.class,
        cromo.regras.RolagemTeste.class,
        cromo.regras.FichaTeste.class,
        cromo.regras.CatalogoTeste.class,
        cromo.regras.GeradorLivroTeste.class,
        cromo.regras.DerivadosTeste.class,
        cromo.regras.CriacaoTeste.class,
        cromo.regras.CombateTeste.class,
        cromo.regras.CiberpsiqueTeste.class,
        cromo.regras.NetrunningTeste.class,
        cromo.regras.RetratosTeste.class,
        cromo.mesa.AcoesTeste.class,
        cromo.mesa.MapaTeste.class,
        cromo.mesa.MestreTeste.class,
        cromo.servidor.PersistenciaTeste.class,
        cromo.servidor.ArmazemTeste.class,
        cromo.servidor.LimitadorTeste.class,
        cromo.mesa.SenhasTeste.class,
        cromo.mesa.PalavrasSenhaTeste.class,
        cromo.servidor.ArmazemSupabaseTeste.class,
        cromo.MainTeste.class,
        cromo.servidor.ServidorTeste.class,
    };

    public static void main(String[] args) {
        int total = 0;
        List<String> falhas = new ArrayList<>();
        for (Class<?> c : CLASSES) {
            Method[] metodos = c.getDeclaredMethods();
            Arrays.sort(metodos, Comparator.comparing(Method::getName));
            for (Method m : metodos) {
                if (!m.isAnnotationPresent(Teste.class)) {
                    continue;
                }
                if (!Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 0) {
                    falhas.add(c.getSimpleName() + "." + m.getName() + ": precisa ser static e sem argumentos");
                    continue;
                }
                total++;
                String nome = c.getSimpleName() + "." + m.getName();
                try {
                    m.setAccessible(true);
                    m.invoke(null);
                    System.out.println("OK     " + nome);
                } catch (InvocationTargetException e) {
                    Throwable causa = e.getCause();
                    System.out.println("FALHA  " + nome + ": " + causa);
                    if (!(causa instanceof Afirmar.Falha)) {
                        causa.printStackTrace(System.out);
                    }
                    falhas.add(nome);
                } catch (IllegalAccessException e) {
                    System.out.println("FALHA  " + nome + ": " + e);
                    falhas.add(nome);
                }
            }
        }
        System.out.println();
        System.out.println(total + " testes, " + falhas.size() + " falhas");
        if (!falhas.isEmpty()) {
            for (String f : falhas) {
                System.out.println("  - " + f);
            }
            System.exit(1);
        }
    }
}
