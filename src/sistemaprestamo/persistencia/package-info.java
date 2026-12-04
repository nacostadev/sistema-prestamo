/**
 * Acceso a datos con JDBC sobre SQL Server (base BDGestionCliente).
 *
 * <p>{@link sistemaprestamo.persistencia.Conexion} es el punto único de conexión
 * (autenticación integrada de Windows); los DAO ejecutan procedimientos almacenados y SQL
 * directo, con transacciones y bloqueo del correlativo de préstamos (sp_getapplock).
 */
package sistemaprestamo.persistencia;
