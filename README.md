# MyBestEffort · Reservas de canchas - Cyber LAB | JAVA

Aplicación de consola en Java para gestionar las reservas de Unión Grass Sintetic. El repositorio reúne la práctica original de NetBeans y una versión ejecutable que permite registrar, listar, actualizar y eliminar reservas. Cada reserva tiene un ID propio y se guarda en un archivo local. La aplicación valida fechas y turnos y evita reservar dos veces la misma cancha en el mismo horario.

## Ejecutar

Descarga `reservas.jar` desde [GitHub Releases](https://github.com/James20i789/MyBestEffort-2025.I-SIS/releases/latest). Requiere Java 21 o posterior. Configura `RESERVAS_USUARIO` y `RESERVAS_CLAVE` con tus propias credenciales.

```bash
read -r -p 'Usuario local: ' RESERVAS_USUARIO
read -rs -p 'Contraseña local: ' RESERVAS_CLAVE
printf '\n'
export RESERVAS_USUARIO RESERVAS_CLAVE
java -jar reservas.jar
```

El archivo predeterminado es `reservas.tsv`. Para elegir otra ubicación, usa `RESERVAS_ARCHIVO`. Para importar un archivo de la práctica original, ejecuta `java -jar reservas.jar --importar venta.txt`.

Para compilar y probar desde el código fuente, ejecuta `ant -f build-reservas.xml test` con un JDK 21 y Apache Ant. El JAR se genera en `dist/reservas.jar`. Consulta la [revisión técnica](docs/revision-tecnica.md).

## AUTOR DEL REPOSITORIO

<table>
  <tr>
    <td align="center" valign="middle" width="120">
      <a href="https://github.com/James20i789"><img src="https://avatars.githubusercontent.com/u/197356014?v=4" width="92" height="92" alt="Avatar de James Rios"></a>
    </td>
    <td valign="middle">
      <strong><code> JamesRios</code></strong><br>
     Programador en formación <strong> | Desarrollo de Prácticas de Laboratorio · 2025.I - Laboratorio. </strong>.
      <br><br>
      <a href="https://github.com/James20i789">@James20i789</a> · <a href="https://www.instagram.com/jamechouu.rs__/">Instagram</a> · <a href="https://web.facebook.com/james.alfredo.3979489/">Facebook</a>
    </td>
  </tr>
</table>

<sub>© 2026 James Rios</sub>
