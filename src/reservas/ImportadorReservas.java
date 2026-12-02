package reservas;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

final class ImportadorReservas {
    private static final String[] SEPARADORES = {"', codigo='", "', cancha='", "', turno='", "', fecha='"};
    private static final Pattern LINEA = Pattern.compile("Reserva\\{nombre='(.*?)', codigo='(.*?)', "
            + "cancha='(.*?)', turno='(.*?)', fecha='(.*?)'\\}");

    private ImportadorReservas() {}

    static List<Reserva> leer(Path archivo) throws IOException {
        List<Reserva> nuevas = new ArrayList<>();
        try (BufferedReader lector = Files.newBufferedReader(archivo, UTF_8)) {
            int numero = 0;
            for (String linea; (linea = lector.readLine()) != null;) {
                numero++;
                try {
                    nuevas.add(parsear(linea));
                } catch (IllegalArgumentException e) {
                    throw new IOException("Línea " + numero + " inválida en " + archivo + ". "
                            + e.getMessage(), e);
                }
            }
        }
        return nuevas;
    }

    private static Reserva parsear(String linea) {
        Matcher campos = LINEA.matcher(linea);
        if (!campos.matches()) {
            throw new IllegalArgumentException("El registro no tiene el formato original.");
        }
        // El formato original no escapaba sus separadores dentro de los campos.
        for (String separador : SEPARADORES) {
            if (linea.indexOf(separador) != linea.lastIndexOf(separador)) {
                throw new IllegalArgumentException("El registro contiene separadores ambiguos.");
            }
        }
        return Reserva.desdeTexto(UUID.randomUUID(), campos.group(1), campos.group(2), campos.group(3),
                campos.group(4), campos.group(5));
    }
}
