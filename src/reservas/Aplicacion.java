package reservas;

import java.io.BufferedReader;
import java.io.Console;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class Aplicacion {
    private final Console terminal = System.console();
    private final BufferedReader entrada = terminal == null
            ? new BufferedReader(new InputStreamReader(System.in, UTF_8)) : null;
    private final PrintWriter salida = terminal == null
            ? new PrintWriter(System.out, true, UTF_8) : terminal.writer();

    public static void main(String[] args) {
        Aplicacion aplicacion = new Aplicacion();
        int estado = aplicacion.ejecutar(args);
        aplicacion.salida.flush();
        if (estado != 0) {
            System.exit(estado);
        }
    }

    private int ejecutar(String[] args) {
        if (args.length == 1 && args[0].equals("--ayuda")) {
            ayuda();
            return 0;
        }
        if (args.length != 0 && !(args.length == 2 && args[0].equals("--importar"))) {
            ayuda();
            return 2;
        }

        String usuario = System.getenv("RESERVAS_USUARIO");
        String clave = System.getenv("RESERVAS_CLAVE");
        if (usuario == null || usuario.isBlank() || clave == null || clave.isBlank()) {
            salida.println("Configura RESERVAS_USUARIO y RESERVAS_CLAVE antes de iniciar.");
            return 2;
        }

        try {
            if (!autenticar(usuario, clave.toCharArray())) {
                salida.println("Acceso denegado.");
                return 1;
            }
            String ruta = System.getenv().getOrDefault("RESERVAS_ARCHIVO", "reservas.tsv");
            if (ruta.isBlank()) {
                throw new IllegalArgumentException("RESERVAS_ARCHIVO debe indicar un archivo.");
            }
            try (AlmacenReservas almacen = AlmacenReservas.abrir(Path.of(ruta))) {
                if (args.length == 2) {
                    List<Reserva> registros = ImportadorReservas.leer(Path.of(args[1]));
                    almacen.agregar(registros);
                    salida.println("Reservas importadas: " + registros.size());
                } else {
                    menu(almacen);
                }
            }
            return 0;
        } catch (EOFException e) {
            salida.println("Entrada finalizada.");
            return 0;
        } catch (IllegalArgumentException | IOException e) {
            salida.println("Error: " + e.getMessage());
            return 1;
        }
    }

    private void ayuda() {
        salida.println("Reservas de canchas de Unión Grass Sintetic");
        salida.println("Uso: java -jar reservas.jar [--ayuda | --importar venta.txt]");
        salida.println("Configura RESERVAS_USUARIO y RESERVAS_CLAVE.");
        salida.println("RESERVAS_ARCHIVO permite elegir la ruta de reservas.tsv.");
    }

    private boolean autenticar(String usuario, char[] clave) throws IOException {
        try {
            for (int intento = 0; intento < 3; intento++) {
                String nuevoUsuario = leer("Usuario: ");
                char[] nuevaClave = leerClave();
                try {
                    if (usuario.equals(nuevoUsuario) && Arrays.equals(clave, nuevaClave)) {
                        return true;
                    }
                } finally {
                    Arrays.fill(nuevaClave, '\0');
                }
                salida.println("Credenciales incorrectas.");
            }
            return false;
        } finally {
            Arrays.fill(clave, '\0');
        }
    }

    private void menu(AlmacenReservas almacen) throws IOException {
        salida.println("\nUnión Grass Sintetic");
        while (true) {
            salida.println("\n1. Crear reservas\n2. Listar reservas\n3. Actualizar reserva\n"
                    + "4. Eliminar reserva\n5. Salir");
            try {
                switch (leer("Opción: ").strip()) {
                    case "1" -> crear(almacen);
                    case "2" -> listar(almacen);
                    case "3" -> actualizar(almacen);
                    case "4" -> eliminar(almacen);
                    case "5" -> {
                        salida.println("Hasta luego.");
                        return;
                    }
                    default -> salida.println("Selecciona una opción del 1 al 5.");
                }
            } catch (IllegalArgumentException e) {
                salida.println(e.getMessage());
            }
        }
    }

    private void crear(AlmacenReservas almacen) throws IOException {
        int cantidad;
        try {
            cantidad = Integer.parseInt(leer("Cantidad de reservas: ").strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ingresa una cantidad entera positiva.");
        }
        if (cantidad < 1) {
            throw new IllegalArgumentException("Ingresa una cantidad entera positiva.");
        }
        List<Reserva> nuevas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            salida.println("Reserva " + (i + 1) + " de " + cantidad);
            String nombre = leer("Nombre del estudiante: ");
            String codigo = leer("Código del estudiante: ");
            nuevas.add(leerReserva(UUID.randomUUID(), nombre, codigo));
        }
        almacen.agregar(nuevas);
        salida.println("Reservas creadas: " + nuevas.size());
        nuevas.forEach(this::mostrar);
    }

    private void listar(AlmacenReservas almacen) {
        if (almacen.listar().isEmpty()) {
            salida.println("No hay reservas registradas.");
        } else {
            almacen.listar().forEach(this::mostrar);
        }
    }

    private void actualizar(AlmacenReservas almacen) throws IOException {
        Reserva anterior = almacen.buscar(leerId());
        String nombre = leer("Nuevo nombre del estudiante: ");
        Reserva actualizada = leerReserva(anterior.id(), nombre, anterior.codigo());
        almacen.actualizar(actualizada);
        salida.println("Reserva actualizada.");
        mostrar(actualizada);
    }

    private void eliminar(AlmacenReservas almacen) throws IOException {
        almacen.eliminar(leerId());
        salida.println("Reserva eliminada.");
    }

    private Reserva leerReserva(UUID id, String nombre, String codigo) throws IOException {
        String cancha = leer("Cancha: ");
        String turno = leer("Turno (Mañana/Noche): ");
        String fecha = leer("Fecha (dd/mm/aaaa): ");
        return Reserva.desdeTexto(id, nombre, codigo, cancha, turno, fecha);
    }

    private UUID leerId() throws IOException {
        return AlmacenReservas.parsearId(leer("ID de reserva: ").strip());
    }

    private void mostrar(Reserva reserva) {
        salida.printf("%s | %s (%s) | %s | %s | %s%n", reserva.id(), reserva.nombre(), reserva.codigo(),
                reserva.cancha(), reserva.turno().etiqueta(), reserva.fechaTexto());
    }

    private String leer(String mensaje) throws IOException {
        salida.print(mensaje);
        salida.flush();
        String texto = terminal == null ? entrada.readLine() : terminal.readLine();
        if (texto == null) {
            throw new EOFException();
        }
        return texto;
    }

    private char[] leerClave() throws IOException {
        if (terminal == null) {
            return leer("Contraseña: ").toCharArray();
        }
        char[] caracteres = terminal.readPassword("Contraseña: ");
        if (caracteres == null) {
            throw new EOFException();
        }
        return caracteres;
    }
}
