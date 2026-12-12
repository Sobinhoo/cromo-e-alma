package cromo.servidor;

import cromo.json.Json;
import cromo.mesa.Mesa;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Grava cada mesa em {pasta}/{codigo}.json com troca atômica do arquivo. */
public final class ArmazemArquivos implements Armazem {
    private final Path pasta;

    public ArmazemArquivos(Path pasta) {
        this.pasta = pasta;
    }

    public Path pasta() {
        return pasta;
    }

    @Override
    public String descricao() {
        return "arquivos em " + pasta.toAbsolutePath();
    }

    @Override
    public void salvar(Mesa mesa) {
        String json;
        synchronized (mesa) {
            json = Json.escrever(mesa.paraMapa());
        }
        try {
            Files.createDirectories(pasta);
            Path destino = pasta.resolve(mesa.codigo + ".json");
            Path tmp = pasta.resolve(mesa.codigo + ".json.tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, destino, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não consegui salvar a mesa " + mesa.codigo, e);
        }
    }

    @Override
    public List<Mesa> carregarTodas() {
        List<Mesa> mesas = new ArrayList<>();
        if (!Files.isDirectory(pasta)) {
            return mesas;
        }
        try (DirectoryStream<Path> arquivos = Files.newDirectoryStream(pasta, "*.json")) {
            for (Path arq : arquivos) {
                try {
                    Mesa m = Mesa.deMapa(Json.comoMapa(Json.ler(Files.readString(arq, StandardCharsets.UTF_8))));
                    if (m.codigo == null || m.codigo.isBlank()) {
                        throw new IllegalStateException("arquivo sem código de mesa");
                    }
                    mesas.add(m);
                } catch (RuntimeException | IOException e) {
                    System.err.println("Aviso: ignorei " + arq.getFileName() + " (" + e.getMessage() + ")");
                }
            }
        } catch (IOException e) {
            System.err.println("Aviso: não consegui ler a pasta " + pasta + " (" + e.getMessage() + ")");
        }
        return mesas;
    }
}
