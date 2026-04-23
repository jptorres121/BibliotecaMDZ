package app.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Gestiona la conexión a MySQL o SQLite.
 * Cambiar el tipo con: ConexionDB.setTipo(TipoBD.MYSQL)
 *                  o:  ConexionDB.setTipo(TipoBD.SQLITE)
 */
public class ConexionDB {

    public enum TipoBD { MYSQL, SQLITE }

    // ── Configuración MySQL ─────────────────────────────
    // Cambia estos valores según tu instalación local
    private static final String MYSQL_URL  = "jdbc:mysql://localhost:3306/mendoza_biblioteca"
                                           + "?useSSL=false&serverTimezone=America/Bogota"
                                           + "&allowPublicKeyRetrieval=true";
    private static final String MYSQL_USER = "root";
    private static final String MYSQL_PASS = "admin";

    // ── Configuración SQLite ────────────────────────────
    // Ruta a tu archivo SQLite local
    private static final String SQLITE_URL = "jdbc:sqlite:C:/Users/juanp/Bases de Datos/mendoza_sqlite.db";

    // ── Estado actual ───────────────────────────────────
    private static TipoBD tipoBD = TipoBD.SQLITE;   // SQLite por defecto
    private static Connection conexion = null;

    // ────────────────────────────────────────────────────

    /** Cambia el motor de base de datos y cierra la conexión anterior */
    public static void setTipo(TipoBD tipo) {
        if (tipoBD != tipo) {
            cerrar();
            tipoBD = tipo;
        }
    }

    public static TipoBD getTipo() { return tipoBD; }

    /**
     * Devuelve la conexión activa (la abre si está cerrada).
     * Si falla, lanza RuntimeException con el mensaje de error.
     */
    public static Connection getConexion() {
        try {
            if (conexion == null || conexion.isClosed()) {
                conexion = crearConexion();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error al verificar conexion: " + e.getMessage(), e);
        }
        return conexion;
    }

    private static Connection crearConexion() {
        try {
            if (tipoBD == TipoBD.MYSQL) {
                // Cargar driver MySQL
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection c = DriverManager.getConnection(MYSQL_URL, MYSQL_USER, MYSQL_PASS);
                System.out.println("[DB] Conectado a MySQL - mendoza_biblioteca");
                return c;
            } else {
                // Cargar driver SQLite
                Class.forName("org.sqlite.JDBC");
                Connection c = DriverManager.getConnection(SQLITE_URL);
                // Habilitar foreign keys en SQLite
                c.createStatement().execute("PRAGMA foreign_keys = ON");
                System.out.println("[DB] Conectado a SQLite - mendoza_biblioteca.db");
                return c;
            }
        } catch (ClassNotFoundException e) {
            String driver = (tipoBD == TipoBD.MYSQL) ? "MySQL Connector/J" : "SQLite JDBC";
            throw new RuntimeException(
                "Driver no encontrado: " + driver + "\n" +
                "Verifica las dependencias en pom.xml.\n" + e.getMessage(), e);
        } catch (SQLException e) {
            throw new RuntimeException(
                "No se pudo conectar a " + tipoBD + ":\n" + e.getMessage() +
                (tipoBD == TipoBD.MYSQL ? "\n→ Verifica que MySQL esté corriendo y las credenciales en ConexionDB.java" : ""), e);
        }
    }

    /** Inicializa la base de datos SQLite con las tablas y datos si no existen */
    public static void inicializarSQLite() {
        setTipo(TipoBD.SQLITE);
        Connection c = getConexion();
        try {
            // Verificar si ya tiene tablas
            var rs = c.createStatement().executeQuery(
                "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='usuarios'");
            rs.next();
            if (rs.getInt(1) > 0) {
                System.out.println("[SQLite] Base de datos ya existe, omitiendo inicializacion.");
                // Asegurarse de que la columna habilitado exista en obras
                asegurarColumnaHabilitado(c);
                return;
            }
        } catch (SQLException ignored) {}

        // Crear tablas y datos desde el script embebido
        String[] sentencias = SQLITE_INIT_SQL.split(";");
        try {
            c.setAutoCommit(false);
            for (String sql : sentencias) {
                String s = sql.trim();
                if (!s.isEmpty() && !s.startsWith("--") && !s.startsWith("PRAGMA")) {
                    c.createStatement().execute(s);
                }
            }
            c.commit();
            c.setAutoCommit(true);
            System.out.println("[SQLite] Base de datos inicializada con datos de ejemplo.");
        } catch (SQLException e) {
            try { c.rollback(); } catch (SQLException ex) { /* ignorar */ }
            throw new RuntimeException("Error inicializando SQLite: " + e.getMessage(), e);
        }
    }

    private static void asegurarColumnaHabilitado(Connection c) {
        // Verifica si la columna habilitado existe en obras; si no, la agrega
        try {
            var rs = c.createStatement().executeQuery("PRAGMA table_info(obras)");
            boolean existe = false;
            while (rs.next()) {
                if ("habilitado".equals(rs.getString("name"))) { existe = true; break; }
            }
            if (!existe) {
                c.createStatement().execute(
                    "ALTER TABLE obras ADD COLUMN habilitado INTEGER NOT NULL DEFAULT 1");
                System.out.println("[SQLite] Columna habilitado agregada a obras.");
            }
        } catch (SQLException e) {
            System.err.println("[SQLite] No se pudo verificar columna habilitado: " + e.getMessage());
        }
    }

    /** Cierra la conexión activa */
    public static void cerrar() {
        if (conexion != null) {
            try { conexion.close(); } catch (SQLException ignored) {}
            conexion = null;
        }
    }

    // ── SQL embebido para auto-inicializar SQLite ───────
    // SQLite tiene autores DIFERENTES a MySQL: Garcia Marquez, Vargas Llosa, Borges, etc.
    private static final String SQLITE_INIT_SQL =
        "PRAGMA foreign_keys = ON;" +
        "CREATE TABLE IF NOT EXISTS usuarios (" +
        "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
        "  nombre TEXT NOT NULL, apellido TEXT NOT NULL," +
        "  email TEXT NOT NULL UNIQUE, password TEXT NOT NULL DEFAULT '1234'," +
        "  habilitado INTEGER NOT NULL DEFAULT 1," +
        "  rol TEXT NOT NULL DEFAULT 'usuario'," +
        "  created_at TEXT DEFAULT (datetime('now')));" +
        "CREATE TABLE IF NOT EXISTS obras (" +
        "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
        "  titulo TEXT NOT NULL, autor TEXT NOT NULL," +
        "  precio REAL NOT NULL, stock INTEGER NOT NULL DEFAULT 0," +
        "  genero TEXT," +
        "  created_at TEXT DEFAULT (datetime('now')));" +
        "CREATE TABLE IF NOT EXISTS compras (" +
        "  id INTEGER PRIMARY KEY AUTOINCREMENT," +
        "  usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE," +
        "  obra_id    INTEGER NOT NULL REFERENCES obras(id)    ON DELETE CASCADE," +
        "  total REAL NOT NULL, fecha TEXT NOT NULL);" +
        // ── usuarios SQLite (diferentes emails que MySQL) ──
        "INSERT INTO usuarios (nombre,apellido,email,password,habilitado,rol) VALUES" +
        "('Isabella','Vargas','isabella@lite.com','1234',1,'usuario')," +
        "('Santiago','Mora','santiago@lite.com','1234',1,'usuario')," +
        "('Camila','Reyes','camila@lite.com','1234',1,'usuario')," +
        "('Nicolas','Castro','nicolas@lite.com','1234',1,'usuario')," +
        "('Daniela','Pinto','daniela@lite.com','1234',1,'usuario')," +
        "('Mateo','Suarez','mateo@lite.com','1234',0,'usuario')," +
        "('Valeria','Leon','valeria@lite.com','1234',1,'usuario')," +
        "('Sebastian','Rojas','sebastian@lite.com','1234',1,'usuario')," +
        "('Admin','SQLite','admin@sqlite.com','admin123',1,'admin');" +
        // ── obras SQLite: Garcia Marquez, Vargas Llosa, Borges, Cortazar, Neruda ──
        "INSERT INTO obras (titulo,autor,precio,stock,genero) VALUES" +
        "('Cien anios de soledad','Gabriel Garcia Marquez',55000,18,'Realismo magico')," +
        "('El amor en los tiempos del colera','Gabriel Garcia Marquez',48000,14,'Romance')," +
        "('El coronel no tiene quien le escriba','Gabriel Garcia Marquez',32000,9,'Ficcion')," +
        "('Cronica de una muerte anunciada','Gabriel Garcia Marquez',36000,11,'Novela')," +
        "('La hojarasca','Gabriel Garcia Marquez',29000,6,'Ficcion')," +
        "('El otonio del patriarca','Gabriel Garcia Marquez',44000,7,'Novela')," +
        "('La ciudad y los perros','Mario Vargas Llosa',47000,10,'Drama')," +
        "('Conversacion en la catedral','Mario Vargas Llosa',52000,8,'Politica')," +
        "('La casa verde','Mario Vargas Llosa',43000,12,'Aventura')," +
        "('Ficciones','Jorge Luis Borges',38000,15,'Cuentos')," +
        "('El Aleph','Jorge Luis Borges',35000,13,'Cuentos')," +
        "('Rayuela','Julio Cortazar',49000,9,'Experimental')," +
        "('Bestiario','Julio Cortazar',31000,7,'Cuentos')," +
        "('Veinte poemas de amor','Pablo Neruda',25000,20,'Poesia')," +
        "('Canto general','Pablo Neruda',42000,6,'Poesia')," +
        "('La voz a ti debida','Pedro Salinas',27000,5,'Poesia');" +
        // ── compras SQLite ──
        "INSERT INTO compras (usuario_id,obra_id,total,fecha) VALUES" +
        "(1,1,55000,'2026-01-08'),(1,4,36000,'2026-01-22')," +
        "(2,7,47000,'2026-02-05'),(2,10,38000,'2026-02-18'),(2,12,49000,'2026-03-02')," +
        "(3,1,55000,'2026-02-22'),(3,8,52000,'2026-03-07')," +
        "(4,2,48000,'2026-01-12'),(4,11,35000,'2026-03-01')," +
        "(5,3,32000,'2026-03-14'),(5,14,25000,'2026-03-17')," +
        "(7,6,44000,'2026-03-22'),(7,9,43000,'2026-04-02')," +
        "(8,12,49000,'2026-04-07'),(8,15,42000,'2026-04-12')";
}
