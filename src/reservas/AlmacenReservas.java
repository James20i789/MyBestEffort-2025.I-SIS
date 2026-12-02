package reservas;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;

final class AlmacenReservas implements AutoCloseable {
    private static final String CABECERA = "id\tnombre\tcodigo\tcancha\tturno\tfecha";

    private final Path archivo;
    private final FileChannel canalBloqueo;
    private List<Reserva> reservas;

    private AlmacenReservas(Path archivo, FileChannel canalBloqueo, List<Reserva> reservas) {
        this.archivo = archivo;
        this.canalBloqueo = canalBloqueo;
        this.reservas = reservas;
    }

    static AlmacenReservas abrir(Path ruta) throws IOException {
        Path absoluta = ruta.toAbsolutePath().normalize();
        if (absoluta.getFileName() == null) {
            throw new IOException("Indica un archivo de reservas dentro de un directorio existente.");
        }
        Path archivo = absoluta.getParent().toRealPath().resolve(absoluta.getFileName());
        Path bloqueo = archivo.resolveSibling(archivo.getFileName() + ".lock");
        if (Files.isSymbolicLink(archivo) || Files.isSymbolicLink(bloqueo)) {
            throw new IOException("La ruta de reservas y su archivo de bloqueo deben ser archivos directos.");
        }

        FileChannel canal = FileChannel.open(bloqueo, CREATE, WRITE);
        try {
            if (canal.tryLock() == null) {
                throw enUso(archivo);
            }
            return new AlmacenReservas(archivo, canal, cargar(archivo));
        } catch (IOException | RuntimeException e) {
            try {
                canal.close();
            } catch (IOException cierre) {
                e.addSuppressed(cierre);
            }
            if (e instanceof OverlappingFileLockException) {
                throw enUso(archivo);
            }
            throw e;
        }
    }

    private static IOException enUso(Path archivo) {
        return new IOException("El archivo de reservas está en uso: " + archivo);
    }

    List<Reserva> listar() {
        return reservas;
    }

    Reserva buscar(UUID id) {
        return reservas.stream().filter(reserva -> reserva.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Reserva no encontrada."));
    }

    void agregar(List<Reserva> nuevas) throws IOException {
        if (nuevas.isEmpty()) {
            return;
        }
        List<Reserva> propuestas = new ArrayList<>(reservas);
        propuestas.addAll(nuevas);
        guardar(propuestas);
    }

    void actualizar(Reserva reserva) throws IOException {
        Reserva anterior = buscar(reserva.id());
        if (!anterior.codigo().equals(reserva.codigo())) {
            throw new IllegalArgumentException("La actualización conserva el código del estudiante.");
        }
        List<Reserva> propuestas = new ArrayList<>(reservas);
        propuestas.set(propuestas.indexOf(anterior), reserva);
        guardar(propuestas);
    }

    void eliminar(UUID id) throws IOException {
        Reserva anterior = buscar(id);
        List<Reserva> propuestas = new ArrayList<>(reservas);
        propuestas.remove(anterior);
        guardar(propuestas);
    }

    private static List<Reserva> cargar(Path archivo) throws IOException {
        if (Files.notExists(archivo)) {
            return List.of();
        }
        try (BufferedReader lector = Files.newBufferedReader(archivo, UTF_8)) {
            if (!CABECERA.equals(lector.readLine())) {
                throw new IOException("Cabecera de reservas inválida en " + archivo);
            }
            List<Reserva> registros = new ArrayList<>();
            Set<UUID> ids = new HashSet<>();
            Set<Reserva.Horario> horarios = new HashSet<>();
            int numero = 1;
            for (String linea; (linea = lector.readLine()) != null;) {
                numero++;
                try {
                    String[] campos = linea.split("\\t", -1);
                    if (campos.length != 6) {
                        throw new IllegalArgumentException("Se esperaban seis campos.");
                    }
                    Reserva reserva = Reserva.desdeTexto(parsearId(campos[0]), campos[1], campos[2],
                            campos[3], campos[4], campos[5]);
                    validarUnicidad(reserva, ids, horarios);
                    registros.add(reserva);
                } catch (IllegalArgumentException e) {
                    throw new IOException("Línea " + numero + " inválida en " + archivo + ". "
                            + e.getMessage(), e);
                }
            }
            return List.copyOf(registros);
        }
    }

    static UUID parsearId(String texto) {
        UUID id;
        try {
            id = UUID.fromString(texto);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Identificador de reserva inválido.");
        }
        if (!id.toString().equalsIgnoreCase(texto)) {
            throw new IllegalArgumentException("Identificador de reserva inválido.");
        }
        return id;
    }

    private static void validarUnicidad(Reserva reserva, Set<UUID> ids, Set<Reserva.Horario> horarios) {
        if (!ids.add(reserva.id())) {
            throw new IllegalArgumentException("Hay un identificador de reserva repetido.");
        }
        if (!horarios.add(reserva.horario())) {
            throw new IllegalArgumentException("Ya existe una reserva para " + reserva.cancha() + " el "
                    + reserva.fechaTexto() + " en el turno " + reserva.turno().etiqueta() + ".");
        }
    }

    private void guardar(List<Reserva> propuestas) throws IOException {
        List<Reserva> registros = List.copyOf(propuestas);
        Set<UUID> ids = new HashSet<>();
        Set<Reserva.Horario> horarios = new HashSet<>();
        for (Reserva reserva : registros) {
            validarUnicidad(reserva, ids, horarios);
        }

        Path temporal = Files.createTempFile(archivo.getParent(), ".reservas-", ".tmp");
        try {
            escribir(temporal, registros);
            Files.move(temporal, archivo, ATOMIC_MOVE, REPLACE_EXISTING);
            reservas = registros;
        } catch (IOException | RuntimeException e) {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException limpieza) {
                e.addSuppressed(limpieza);
            }
            if (e instanceof AtomicMoveNotSupportedException) {
                throw new IOException("El directorio de reservas debe admitir reemplazo atómico.", e);
            }
            throw e;
        }
    }

    private static void escribir(Path temporal, List<Reserva> registros) throws IOException {
        try (FileChannel canal = FileChannel.open(temporal, WRITE);
             BufferedWriter escritor = new BufferedWriter(Channels.newWriter(canal, UTF_8))) {
            escritor.write(CABECERA);
            escritor.newLine();
            for (Reserva reserva : registros) {
                escritor.write(String.join("\t", reserva.id().toString(), reserva.nombre(), reserva.codigo(),
                        reserva.cancha(), reserva.turno().etiqueta(), reserva.fechaTexto()));
                escritor.newLine();
            }
            escritor.flush();
            canal.force(true);
        }
    }

    @Override
    public void close() throws IOException {
        canalBloqueo.close();
    }
}
