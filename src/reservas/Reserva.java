package reservas;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

record Reserva(UUID id, String nombre, String codigo, String cancha, Turno turno, LocalDate fecha) {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter
            .ofPattern("dd/MM/uuuu", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern ESPACIOS = Pattern.compile("(?U)\\s+");

    Reserva {
        Objects.requireNonNull(id);
        nombre = texto(nombre, "nombre");
        codigo = texto(codigo, "código");
        cancha = texto(cancha, "cancha");
        Objects.requireNonNull(turno);
        if (fecha.getYear() < 1 || fecha.getYear() > 9999) {
            throw new IllegalArgumentException("La fecha debe tener un año entre 0001 y 9999.");
        }
    }

    static Reserva desdeTexto(UUID id, String nombre, String codigo, String cancha,
                              String turno, String fecha) {
        LocalDate dia;
        try {
            dia = LocalDate.parse(fecha.strip(), FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Ingresa una fecha real con formato dd/mm/aaaa.");
        }
        return new Reserva(id, nombre, codigo, cancha, Turno.desdeTexto(turno), dia);
    }

    String fechaTexto() {
        return FORMATO_FECHA.format(fecha);
    }

    Horario horario() {
        return new Horario(cancha.toLowerCase(Locale.ROOT), turno, fecha);
    }

    private static String texto(String valor, String campo) {
        if (valor.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("El campo " + campo + " contiene caracteres de control.");
        }
        String normalizado = Normalizer.normalize(ESPACIOS.matcher(valor).replaceAll(" ").strip(),
                Normalizer.Form.NFC);
        if (normalizado.isEmpty()) {
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        }
        return normalizado;
    }

    enum Turno {
        MANANA("Mañana"),
        NOCHE("Noche");

        private final String etiqueta;

        Turno(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        String etiqueta() {
            return etiqueta;
        }

        static Turno desdeTexto(String valor) {
            return switch (texto(valor, "turno").toLowerCase(Locale.ROOT)) {
                case "mañana", "manana" -> MANANA;
                case "noche" -> NOCHE;
                default -> throw new IllegalArgumentException("El turno debe ser Mañana o Noche.");
            };
        }
    }

    record Horario(String cancha, Turno turno, LocalDate fecha) {}
}
