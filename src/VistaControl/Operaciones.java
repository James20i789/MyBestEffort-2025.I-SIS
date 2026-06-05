/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package VistaControl;


import MODEL.Reservas;
import UTIL.Lectura;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Objects;
import java.util.Scanner;

/**
 *
 * @JK James Rios
 */
public class Operaciones {

    static Lectura JK = new Lectura();
    static Reservas[] r = new Reservas[100];
    static int reservasIndex = 0;

    // CREAR RESERVA
    public static void crearReserva() {
        System.out.print("Número de reservas a registrar: ");
        int n = JK.entero();
        for (int i = 0; i < n; i++) {
            System.out.println("NOMBRE DEL ESTUDIANTE: ");
            String nombre = JK.cadena();
            System.out.println("CÓDIGO: ");
            String codigo = JK.cadena();
            System.out.println("CANCHA: ");
            String cancha = JK.cadena();
            System.out.print("Turno (Mañana/Noche): ");
            String turno = JK.cadena();
            System.out.print("Fecha (dd/mm/yyyy): ");
            String fecha = JK.cadena();

            r[reservasIndex++] = new Reservas(nombre, codigo, cancha, turno, fecha);
        }
    }

    // VER RESERVAS
    public static void verReservas() {
        if (reservasIndex > 0) {
            System.out.println(" ----- |RESERVAS REGISTRADAS| ----");
            for (int i = 0; i < reservasIndex; i++) {
                System.out.println(r[i]);
            }
        } else {
            System.out.println("NO SE ENCONTRARON RESERVAS DISPONIBLES");
        }
    }

    // ACTUALIZAR RESERVA
    public static void actualizarReserva() {
        Scanner sc = new Scanner(System.in);
        System.out.print("Ingrese el código del estudiante para actualizar la reserva: ");
        String codigo = sc.nextLine();

        for (int i = 0; i < reservasIndex; i++) {
            if (r[i].getCodigo().equals(codigo)) {
                System.out.print("Nuevo Nombre del Estudiante: ");
                r[i].setNombre(sc.nextLine());
                System.out.print("Nueva Cancha: ");
                r[i].setCancha(sc.nextLine());
                System.out.print("Nuevo Turno (Mañana/Noche): ");
                r[i].setTurno(sc.nextLine());
                System.out.print("Nueva Fecha (dd/mm/yyyy): ");
                r[i].setFecha(sc.nextLine());

                guardarReservasEnArchivo();
                System.out.println("Reserva actualizada exitosamente.");
                return;
            }
        }
        System.out.println("Reserva no encontrada.");
    }

    // ELIMINAR RESERVA
    public static void eliminarReserva() {
        Scanner sc = new Scanner(System.in);
        System.out.print("Ingrese el código del estudiante para eliminar la reserva: ");
        String cod = sc.nextLine();

        for (int i = 0; i < reservasIndex; i++) {
            if (r[i].getCodigo().equals(cod)) {
                for (int j = i; j < reservasIndex - 1; j++) {
                    r[j] = r[j + 1];
                }
                r[--reservasIndex] = null;
                guardarReservasEnArchivo();
                System.out.println("Reserva eliminada exitosamente.");
                return;
            }
        }
        System.out.println("Reserva no encontrada.");
    }

    // GUARDAR EN ARCHIVO
    private static void guardarReservasEnArchivo() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("venta.txt"))) {
            for (int i = 0; i < reservasIndex; i++) {
                writer.write(r[i].toString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error al guardar las reservas en el archivo.");
        }
    }
}