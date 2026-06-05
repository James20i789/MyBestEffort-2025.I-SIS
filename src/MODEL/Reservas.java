/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package MODEL;

/**
 *
 * @JK James Rios
 */
public class Reservas {

    private String nombre;
    private String codigo;
    private String cancha;
    private String turno;
    private String fecha;

    public Reservas(String nombre, String codigo, String cancha, String turno, String fecha) {
        this.nombre = nombre;
        this.codigo = codigo;
        this.cancha = cancha;
        this.turno = turno;
        this.fecha = fecha;
    }

    // Getters y setters (nombres sin acento)
    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getCancha() {
        return cancha;
    }

    public void setCancha(String cancha) {
        this.cancha = cancha;
    }

    public String getTurno() {
        return turno;
    }

    public void setTurno(String turno) {
        this.turno = turno;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    @Override
    public String toString() {
        return "Reserva{nombre='" + nombre + "', codigo='" + codigo + "', cancha='" + cancha
                + "', turno='" + turno + "', fecha='" + fecha + "'}";
    }
}
