/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package VistaControl;
import UTIL.Lectura;
import VistaControl.Operaciones;
import static VistaControl.Operaciones.crearReserva;
import static VistaControl.Operaciones.verReservas;


/**
 *
 * @JK James Rios
 */
public class Menu_General {
  private static Lectura JK = new Lectura();
    private static int intentos = 0;
    private static boolean acceso = false;

    // LOGIN
    public static void validar() {
        do {
            System.out.print("USER: ");
            String user = JK.cadena();
            System.out.print("PASSWORD: ");
            String pass = JK.cadena();
            if (user.equals("James") && pass.equals("61126141")) {
                acceso = true;
                System.out.println("\n><><><><><><><><><><><><><><><><><><><><><><><><>");
                System.out.println("       |BIENVENIDO A UNION GRASS SINTETIC|       ");
                System.out.println("><><><><><><><><><><><><><><><><><><><><><><><><>");
                System.out.println(" |USUARIO| " + user);
                menu_opcion_principal();
                break;
            } else {
                System.out.println(" ------ |CREDENCIALES INCORRECTAS| ------- ");
                intentos++;
            }
        } while (intentos < 3);

        if (!acceso) {
            System.out.println("------ ACCESO DENEGADO: Programa finalizado. ------");
            JK.cerrar();
        }
    }

    // MENÚ PRINCIPAL
    public static void menu_opcion_principal() {
        int opcion;
        do {
            System.out.println("\n=============================================");
            System.out.println(" -------------- MENU PRINCIPAL ------------ ");
            System.out.println("=============================================");
            System.out.println("1. Crear Reserva");
            System.out.println("2. Ver Reservas");
            System.out.println("3. Actualizar Reserva");
            System.out.println("4. Eliminar Reserva");
            System.out.println("5. Salir");
            System.out.print("  MAIN MENU SELECTION   |1-5|: ");
            opcion = JK.entero();

            switch (opcion) {
                case 1:
                    Operaciones.crearReserva();
                    break;
                case 2:
                    Operaciones.verReservas();
                    break;
                case 3:
                    Operaciones.actualizarReserva();
                    break;
                case 4:
                    Operaciones.eliminarReserva();
                    break;
                case 5:
                    System.out.println(" ---------- |GRACIAS POR USAR EL SISTEMA. HASTA LUEGO| ------");
                    JK.cerrar();
                    break;
                default:
                    System.out.println("Opción no válida. Intentar nuevamente.");
            }
        } while (opcion != 5);
    }
}