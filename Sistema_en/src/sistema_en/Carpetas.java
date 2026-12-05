/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sistema_en;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

/**
 * Utilidades para crear, verificar y mover las carpetas locales que usa la
 * aplicacion (cotizaciones, imagenes y estructura de trabajo).
 *
 * @author ares
 */
public class Carpetas {

    private static boolean exito_cambiar_carpeta_cotizaciones;

    /**
     * Clase de utilidad: no se instancia.
     */
    private Carpetas() {
    }

    /**
     * Crea una carpeta local, incluyendo las carpetas padre que falten.
     *
     * @param rutaCarpeta ruta de la carpeta a crear
     */
    public static void crearCarpetaLocal(String rutaCarpeta) {
        try {
            Path path = Paths.get(rutaCarpeta);
        
            // Verifica si la carpeta ya existe; si no, la crea (incluyendo las carpetas padre si faltan)
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                System.out.println("✅ Carpeta local creada con éxito en: " + path.toAbsolutePath());
            } else {
                System.out.println("ℹ️ La carpeta local ya existe.");
            }
        
        } catch (IOException e) {
            System.err.println("❌ Error al crear la carpeta local: " + e.getMessage());
        }
    }
    
    /**
     * Comprueba si una ruta existe y ademas es una carpeta.
     *
     * @param rutaCarpeta ruta a verificar
     * @return {@code true} si la ruta existe y es un directorio
     */
    public static boolean verificarCarpetaExiste(String rutaCarpeta) {
    Path path = Paths.get(rutaCarpeta);
    
    // Retorna true si la ruta existe Y además es una carpeta (no un archivo plano)
    return Files.exists(path) && Files.isDirectory(path);
}
    
    /**
     * Mueve la carpeta de cotizaciones desde la ruta antigua a la nueva y, si
     * no existia, la crea en la ubicacion nueva.
     *
     * @param rutaAntigua             ruta anterior de la carpeta base
     * @param rutaNueva               ruta nueva de la carpeta base
     * @param nombreCarpetaCotizaciones nombre de la subcarpeta de cotizaciones
     */
    public static void actualizarRutaCotizaciones(String rutaAntigua, String rutaNueva, String nombreCarpetaCotizaciones) {
    java.nio.file.Path pathAntiguo = java.nio.file.Paths.get(rutaAntigua, nombreCarpetaCotizaciones);
    java.nio.file.Path pathNuevo = java.nio.file.Paths.get(rutaNueva, nombreCarpetaCotizaciones);
    
    try {
        // Si la ruta cambió y la carpeta en el directorio antiguo realmente existe
        if (!rutaAntigua.equals(rutaNueva) && java.nio.file.Files.exists(pathAntiguo)) {
            
            // Nos aseguramos de que la ruta nueva exista antes de mover
            java.nio.file.Path directorioNuevoPadre = java.nio.file.Paths.get(rutaNueva);
            if (!java.nio.file.Files.exists(directorioNuevoPadre)) {
                java.nio.file.Files.createDirectories(directorioNuevoPadre);
            }
            
            // Movemos la carpeta con todo su contenido a la nueva ubicación
            java.nio.file.Files.move(pathAntiguo, pathNuevo, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            System.out.println("✅ Las cotizaciones se movieron exitosamente a la nueva ruta configurada.");
            exito_cambiar_carpeta_cotizaciones = true;
            
        } else {
            // Si no existía antes o es la primera vez, simplemente nos aseguramos de crearla en la nueva ruta
            if (!java.nio.file.Files.exists(pathNuevo)) {
                java.nio.file.Files.createDirectories(pathNuevo);
                System.out.println("📁 Carpeta de cotizaciones creada en la nueva ruta.");
                
                exito_cambiar_carpeta_cotizaciones = true;
            }
        }
    } catch (java.io.IOException e) {
        System.err.println("❌ Error al gestionar el cambio de ruta de las cotizaciones: " + e.getMessage());
        exito_cambiar_carpeta_cotizaciones = false;
    }
}
    
    /**
     * Indica el resultado de la ultima operacion de cambio de ruta de
     * cotizaciones.
     *
     * @return {@code true} si el ultimo cambio de ruta se completo con exito
     */
    public static boolean Carpetas_cambio_cotizaciones(){
        
        return exito_cambiar_carpeta_cotizaciones;
        
    }

    /**
     * Elimina las carpetas locales de evidencias de trabajos que ya no existen.
     *
     * <p>Solo revisa {@code Pictures/Sistema_EN} (o su equivalente en el
     * sistema operativo) y solo borra carpetas cuyo nombre empieza por
     * {@code Trabajo_}. No toca ningun otro archivo ni carpeta.</p>
     *
     * @param idsTrabajoValidos ids de los trabajos que siguen existiendo
     * @return arreglo de dos posiciones: {eliminadas, fallidas}
     */
    public static int[] limpiarCarpetasLocalesHuerfanas(Set<Integer> idsTrabajoValidos) {
        int eliminadas = 0;
        int fallidas = 0;

        Path base = ObtenerImagenes.obtenerCarpetaImagenes().resolve("Sistema_EN");
        if (!Files.isDirectory(base)) {
            return new int[]{0, 0};
        }

        // Sin una lista confiable de trabajos no se borra nada: un fallo de
        // consulta no debe interpretarse como "no existe ningun trabajo".
        if (idsTrabajoValidos == null || idsTrabajoValidos.isEmpty()) {
            return new int[]{0, 0};
        }

        Set<Integer> validos = idsTrabajoValidos;

        try (java.util.stream.Stream<Path> hijos = Files.list(base)) {
            java.util.Iterator<Path> it = hijos.iterator();
            while (it.hasNext()) {
                Path hijo = it.next();
                if (!Files.isDirectory(hijo)) {
                    continue;
                }

                Integer idTrabajo = extraerIdTrabajoDeCarpetaLocal(hijo.getFileName().toString());
                if (idTrabajo == null || validos.contains(idTrabajo)) {
                    continue;
                }

                try {
                    eliminarRecursivo(hijo);
                    eliminadas++;
                    System.out.println("🗑️ Carpeta local huerfana eliminada: " + hijo);
                } catch (IOException e) {
                    fallidas++;
                    System.err.println("No se pudo eliminar la carpeta local " + hijo + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            fallidas++;
            System.err.println("Error al limpiar las carpetas locales huerfanas: " + e.getMessage());
        }

        return new int[]{eliminadas, fallidas};
    }

    private static Integer extraerIdTrabajoDeCarpetaLocal(String nombreCarpeta) {
        if (nombreCarpeta == null || !nombreCarpeta.startsWith("Trabajo_")) {
            return null;
        }
        String[] partes = nombreCarpeta.split("_");
        if (partes.length < 2) {
            return null;
        }
        try {
            return Integer.parseInt(partes[1]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void eliminarRecursivo(Path ruta) throws IOException {
        if (Files.isDirectory(ruta)) {
            try (java.util.stream.Stream<Path> hijos = Files.list(ruta)) {
                java.util.Iterator<Path> it = hijos.iterator();
                while (it.hasNext()) {
                    eliminarRecursivo(it.next());
                }
            }
        }
        Files.deleteIfExists(ruta);
    }
 
/**
 * Utilidades para localizar la carpeta de imagenes del usuario.
 */
public class ObtenerImagenes {
    /**
     * Clase de utilidad: no se instancia.
     */
    private ObtenerImagenes() {
    }

    /**
     * Metodo de prueba que imprime la carpeta de imagenes detectada.
     *
     * @param args argumentos de linea de comandos (no se utilizan)
     */
    public static void main(String[] args) {
        Path rutaImagenes = obtenerCarpetaImagenes();
        System.out.println("Ruta: " + rutaImagenes);
    }

    /**
     * Detecta la carpeta de imagenes del usuario segun el sistema operativo.
     *
     * @return ruta de la carpeta de imagenes
     */
    public static Path obtenerCarpetaImagenes() {
        String userHome = System.getProperty("user.home");
        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            // Windows suele usar "Pictures" o "Imágenes" dependiendo de la localización,
            // pero el estándar moderno en Java NIO o JNA usa "Pictures" o se lee del registro.
            // Una forma segura en Windows en español/inglés es verificar cuál existe:
            Path p1 = Paths.get(userHome, "Pictures");
            Path p2 = Paths.get(userHome, "Imágenes");
            return java.nio.file.Files.exists(p1) ? p1 : (java.nio.file.Files.exists(p2) ? p2 : p1);
        } else {
            // Linux y macOS usan "Pictures" o "Imágenes"
            Path p1 = Paths.get(userHome, "Pictures");
            Path p2 = Paths.get(userHome, "Imágenes");
            return java.nio.file.Files.exists(p2) ? p2 : p1;
        }
    }
}
}
