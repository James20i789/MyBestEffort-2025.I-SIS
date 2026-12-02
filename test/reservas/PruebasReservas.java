package reservas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class PruebasReservas {
    private static final String USUARIO = "operador-pruebas";
    private static final String CLAVE = "clave de prueba";
    private static final String ACCESO = USUARIO + "\n" + CLAVE + "\n";

    public static void main(String[] args) throws Exception {
        Path jar = Path.of(args[0]);
        Path temporal = Files.createTempDirectory("pruebas-reservas-");
        try {
            autenticacion(jar, temporal.resolve("acceso.tsv"));
            flujoPrincipal(jar, temporal.resolve("flujo.tsv"));
            loteInvalido(jar, temporal.resolve("lote.tsv"));
            importacion(jar, temporal);
            datosDanados(jar, temporal.resolve("danado.tsv"));
            bloqueo(jar, temporal.resolve("bloqueo.tsv"));
            falloDeEscritura(temporal.resolve("fallo.tsv"));
            capacidad(temporal.resolve("capacidad.tsv"));
            System.out.println("8 escenarios de reservas superados.");
        } finally {
            try (var rutas = Files.walk(temporal)) {
                for (Path ruta : rutas.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(ruta);
                }
            }
        }
    }

    private static void autenticacion(Path jar, Path archivo) throws Exception {
        esperar(ejecutar(jar, archivo, "", false, "--ayuda"), 0, "java -jar reservas.jar");
        esperar(ejecutar(jar, archivo, "", false, "--importar"), 2, "Uso:");
        esperar(ejecutar(jar, archivo, "", false), 2, "Configura RESERVAS_USUARIO");
        Resultado denegado = ejecutar(jar, archivo, "otro\nerror\n".repeat(3) + ACCESO, true);
        esperar(denegado, 1, "Acceso denegado.");
        comprobar(!Files.exists(archivo.resolveSibling("acceso.tsv.lock")),
                "Una sesión denegada no debe abrir el almacenamiento.");
        esperar(ejecutar(jar, archivo, USUARIO + "\n", true), 0, "Entrada finalizada.");
    }

    private static void flujoPrincipal(Path jar, Path archivo) throws Exception {
        String carga = ACCESO + "opción inválida\n1\n2\n"
                + "María O'Connor\n001\nCancha 1\nmanana\n29/02/2024\n"
                + "María O'Connor\n001\nCancha 1\nNoche\n29/02/2024\n5\n";
        Resultado creada = ejecutar(jar, archivo, carga, true);
        esperar(creada, 0, "Selecciona una opción del 1 al 5.", "Reservas creadas: 2", "Mañana");
        List<String> registros = Files.readAllLines(archivo);
        comprobar(registros.size() == 3, "Deben guardarse dos horarios con el mismo código.");
        String id = registros.get(1).split("\t")[0];
        String otroId = registros.get(2).split("\t")[0];

        Resultado conflicto = ejecutar(jar, archivo,
                ACCESO + "3\n" + id + "\nMaría\nCANCHA   1\nNoche\n29/02/2024\n5\n", true);
        esperar(conflicto, 0, "Ya existe una reserva");
        comprobar(registros.equals(Files.readAllLines(archivo)), "El cruce no debe alterar el archivo.");

        Resultado actualizada = ejecutar(jar, archivo,
                ACCESO + "3\n" + id + "\nMaría Gómez\nCancha 2\nNoche\n01/03/2024\n5\n", true);
        esperar(actualizada, 0, "Reserva actualizada.", "María Gómez (001)");
        Resultado listada = ejecutar(jar, archivo, ACCESO + "2\n5\n", true);
        esperar(listada, 0, id + " | María Gómez (001)", otroId + " | María O'Connor (001)");

        esperar(ejecutar(jar, archivo, ACCESO + "4\n1-1-1-1-1\n4\n" + id + "\n5\n", true), 0,
                "Identificador de reserva inválido.", "Reserva eliminada.");
        Resultado restante = ejecutar(jar, archivo, ACCESO + "2\n4\n" + id + "\n5\n", true);
        esperar(restante, 0, otroId, "Reserva no encontrada.");
        comprobar(!restante.salida().contains(id), "La reserva eliminada no debe reaparecer.");
        esperar(ejecutar(jar, archivo, ACCESO + "4\n" + otroId + "\n5\n", true), 0, "Reserva eliminada.");
        esperar(ejecutar(jar, archivo, ACCESO + "2\n5\n", true), 0, "No hay reservas registradas.");
    }

    private static void loteInvalido(Path jar, Path archivo) throws Exception {
        String registro = "Ana\nA1\nCampo 1\nMañana\n29/02/2024\n";
        String menu = ACCESO + "1\ncero\n1\n0\n1\n-2\n1\n1\n";
        esperar(ejecutar(jar, archivo, menu + "Ana\nA1\nCampo 1\nMañana\n29/02/2025\n5\n", true),
                0, "Ingresa una cantidad entera positiva.", "fecha real");
        esperar(ejecutar(jar, archivo, ACCESO + "1\n1\nAna\nA1\nCampo 1\nTarde\n01/03/2025\n5\n", true),
                0, "El turno debe ser Mañana o Noche.");
        esperar(ejecutar(jar, archivo, ACCESO + "1\n1\nAna\n \nCampo 1\nMañana\n01/03/2025\n5\n", true),
                0, "El campo código es obligatorio.");
        esperar(ejecutar(jar, archivo, ACCESO + "1\n2\n" + registro
                + "Luis\nB2\nCAMPO  1\nMANANA\n29/02/2024\n5\n", true), 0, "Ya existe una reserva");
        esperar(ejecutar(jar, archivo, ACCESO + "1\n2\n" + registro + "Luis\n", true), 0, "Entrada finalizada.");
        comprobar(!Files.exists(archivo), "No se debe guardar ninguna parte de un lote fallido.");
    }

    private static void importacion(Path jar, Path directorio) throws Exception {
        Path archivo = directorio.resolve("importada.tsv");
        Path venta = directorio.resolve("venta.txt");
        String registro = new MODEL.Reservas("Luís d'Ávila", "B2", "Cancha 3", "Noche", "09/01/2024").toString();
        String segundo = new MODEL.Reservas("Ana", "A1", "Cancha 3", "Mañana", "09/01/2024").toString();
        Files.writeString(venta, registro + "\nregistro roto\n");
        esperar(ejecutar(jar, archivo, ACCESO, true, "--importar", venta.toString()), 1, "Línea 2 inválida");
        comprobar(!Files.exists(archivo), "Una importación inválida no debe producir un archivo parcial.");

        String ambiguo = new MODEL.Reservas("Ana', codigo='otro", "A1", "Cancha 3",
                "Mañana", "09/01/2024").toString();
        Files.writeString(venta, ambiguo + "\n");
        esperar(ejecutar(jar, archivo, ACCESO, true, "--importar", venta.toString()), 1, "separadores ambiguos");

        String contenido = registro + "\n" + segundo + "\n";
        Files.writeString(venta, contenido);
        esperar(ejecutar(jar, archivo, ACCESO, true, "--importar", venta.toString()), 0, "Reservas importadas: 2");
        List<String> persistidas = Files.readAllLines(archivo);
        esperar(ejecutar(jar, archivo, ACCESO + "2\n5\n", true), 0, "Luís d'Ávila (B2)", "Ana (A1)");
        esperar(ejecutar(jar, archivo, ACCESO, true, "--importar", venta.toString()), 1, "Ya existe una reserva");
        comprobar(persistidas.equals(Files.readAllLines(archivo)), "Un conflicto no debe reemplazar el archivo.");
        comprobar(contenido.equals(Files.readString(venta)), "La importación conserva el original.");
    }

    private static void datosDanados(Path jar, Path archivo) throws Exception {
        Files.writeString(archivo, "cabecera incorrecta\n");
        esperar(ejecutar(jar, archivo, ACCESO + "5\n", true), 1, "Cabecera de reservas inválida");
        comprobar(Files.readString(archivo).equals("cabecera incorrecta\n"), "Se debe conservar el archivo inválido.");
        String duplicados = "id\tnombre\tcodigo\tcancha\tturno\tfecha\n"
                + UUID.randomUUID() + "\tAlex\t001\tCancha 2\tNoche\t01/02/2025\n"
                + UUID.randomUUID() + "\tAlex\t001\tCANCHA  2\tNoche\t01/02/2025\n";
        Files.writeString(archivo, duplicados);
        esperar(ejecutar(jar, archivo, ACCESO, true), 1, "Línea 3 inválida", "Ya existe una reserva");
        comprobar(Files.readString(archivo).equals(duplicados), "El programa no debe reemplazar datos duplicados.");
    }

    private static void bloqueo(Path jar, Path archivo) throws Exception {
        try (AlmacenReservas almacen = AlmacenReservas.abrir(archivo)) {
            comprobar(almacen.listar().isEmpty(), "El almacén de bloqueo debe estar vacío.");
            esperar(ejecutar(jar, archivo, ACCESO + "5\n", true), 1, "El archivo de reservas está en uso");
        }
        esperar(ejecutar(jar, archivo, ACCESO + "2\n5\n", true), 0, "No hay reservas registradas.");
    }

    private static void falloDeEscritura(Path archivo) throws Exception {
        try (AlmacenReservas almacen = AlmacenReservas.abrir(archivo)) {
            Files.createDirectory(archivo);
            try {
                almacen.agregar(List.of(reserva("Cancha 1")));
                throw new AssertionError("No se debe poder reemplazar un directorio con un archivo.");
            } catch (IOException esperado) {
                comprobar(almacen.listar().isEmpty(), "Un fallo en disco no debe confirmar la reserva en memoria.");
                comprobar(Files.isDirectory(archivo), "El destino previo debe conservarse.");
                try (var temporales = Files.list(archivo.getParent())) {
                    comprobar(temporales.noneMatch(ruta -> ruta.getFileName().toString().endsWith(".tmp")),
                            "Un fallo en disco debe limpiar el temporal.");
                }
            }
        }
    }

    private static void capacidad(Path archivo) throws Exception {
        List<Reserva> reservas = IntStream.rangeClosed(1, 101)
                .mapToObj(numero -> reserva("Cancha " + numero)).toList();
        try (AlmacenReservas almacen = AlmacenReservas.abrir(archivo)) {
            almacen.agregar(reservas);
        }
        try (AlmacenReservas almacen = AlmacenReservas.abrir(archivo)) {
            comprobar(reservas.equals(almacen.listar()), "La reserva 101 debe sobrevivir al reinicio.");
        }
    }

    private static Reserva reserva(String cancha) {
        return Reserva.desdeTexto(UUID.randomUUID(), "Alex", "001", cancha, "Noche", "01/02/2025");
    }

    private static Resultado ejecutar(Path jar, Path archivo, String entrada, boolean configurar, String... args)
            throws IOException, InterruptedException {
        List<String> comando = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-jar", jar.toString()));
        comando.addAll(List.of(args));
        ProcessBuilder proceso = new ProcessBuilder(comando).redirectErrorStream(true);
        proceso.environment().remove("RESERVAS_USUARIO");
        proceso.environment().remove("RESERVAS_CLAVE");
        proceso.environment().put("RESERVAS_ARCHIVO", archivo.toString());
        if (configurar) {
            proceso.environment().put("RESERVAS_USUARIO", USUARIO);
            proceso.environment().put("RESERVAS_CLAVE", CLAVE);
        }
        Process ejecutado = proceso.start();
        try (var escritor = ejecutado.getOutputStream()) {
            escritor.write(entrada.getBytes(UTF_8));
        }
        String salida = new String(ejecutado.getInputStream().readAllBytes(), UTF_8);
        return new Resultado(ejecutado.waitFor(), salida);
    }

    private static void esperar(Resultado resultado, int estado, String... fragmentos) {
        comprobar(resultado.estado() == estado, "Estado inesperado: " + resultado);
        for (String fragmento : fragmentos) {
            comprobar(resultado.salida().contains(fragmento), "Falta «" + fragmento + "» en " + resultado);
        }
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }

    private record Resultado(int estado, String salida) {}
}
