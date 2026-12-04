package sistemaprestamo.controlador;

import java.sql.SQLException;
import java.util.List;
import javax.swing.JOptionPane;
import sistemaprestamo.modelo.Cliente;
import sistemaprestamo.modelo.Sesion;
import sistemaprestamo.modelo.Usuario;
import sistemaprestamo.modelo.ValidadorCliente;
import sistemaprestamo.persistencia.ClienteDAO;
import sistemaprestamo.vista.PantallaClientes;

public class ClienteController
{

  private final PantallaClientes vista;
  private final ClienteDAO clienteDAO;

  public ClienteController(PantallaClientes vista)
  {
    this(vista, new ClienteDAO());
  }

  public ClienteController(PantallaClientes vista, ClienteDAO clienteDAO)
  {
    this.vista = vista;
    this.clienteDAO = clienteDAO;
  }

  public void iniciar()
  {
    listar();
  }

  public void registrar()
  {
    try
    {
      Usuario.validarSesionIniciada(Sesion.getUsuario());
      Cliente cliente = vista.obtenerClienteFormulario();
      ValidadorCliente.validar(cliente);
      ValidadorCliente.validarDocumentoUnico(cliente, clienteDAO.buscarPorDocumento(cliente.getNumeroDocumento()));
      String codigo = clienteDAO.registrar(cliente);
      vista.mostrarMensaje("Cliente registrado correctamente. Código: " + codigo,
          "Registro", JOptionPane.INFORMATION_MESSAGE);
      vista.limpiarFormulario();
      listar();
    }
    catch (IllegalArgumentException excepcion)
    {
      vista.mostrarMensaje(excepcion.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
    }
    catch (SQLException excepcion)
    {
      vista.mostrarMensaje("No se pudo registrar el cliente: " + excepcion.getMessage(),
          "Error de base de datos", JOptionPane.ERROR_MESSAGE);
    }
  }

  public void actualizar()
  {
    try
    {
      Usuario.validarSesionIniciada(Sesion.getUsuario());
      Cliente cliente = vista.obtenerClienteFormulario();
      if (cliente.getCodigo().isEmpty())
      {
        throw new IllegalArgumentException("Seleccione un cliente de la lista antes de actualizarlo.");
      }
      ValidadorCliente.validar(cliente);
      ValidadorCliente.validarRegistrado(clienteDAO.buscarPorCodigo(cliente.getCodigo()));
      ValidadorCliente.validarDocumentoUnico(cliente, clienteDAO.buscarPorDocumento(cliente.getNumeroDocumento()));
      clienteDAO.actualizar(cliente);
      vista.mostrarMensaje("La información del cliente fue actualizada correctamente.",
          "Actualización", JOptionPane.INFORMATION_MESSAGE);
      vista.limpiarFormulario();
      listar();
    }
    catch (IllegalArgumentException excepcion)
    {
      vista.mostrarMensaje(excepcion.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
    }
    catch (SQLException excepcion)
    {
      vista.mostrarMensaje("No se pudo actualizar el cliente: " + excepcion.getMessage(),
          "Error de base de datos", JOptionPane.ERROR_MESSAGE);
    }
  }

  public void desactivar(Cliente seleccionado)
  {
    try
    {
      Usuario.validarSesionIniciada(Sesion.getUsuario());
      String codigo = seleccionado.getCodigo();
      Cliente cliente = clienteDAO.buscarPorCodigo(codigo);
      ValidadorCliente.validarRegistrado(cliente);
      ValidadorCliente.validarPuedeDesactivarse(clienteDAO.listarEstadosPrestamos(codigo));

      if (!vista.confirmar("¿Desea desactivar al cliente " + (cliente.getNombres() + " " + cliente.getApellidos()) + "?",
          "Confirmar desactivación"))
      {
        return;
      }
      clienteDAO.desactivar(codigo);
      vista.mostrarMensaje("Cliente desactivado correctamente.",
          "Desactivación", JOptionPane.INFORMATION_MESSAGE);
      vista.limpiarFormulario();
      listar();
    }
    catch (IllegalArgumentException excepcion)
    {
      vista.mostrarMensaje(excepcion.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
    }
    catch (SQLException excepcion)
    {
      vista.mostrarMensaje("No se pudo desactivar el cliente: " + excepcion.getMessage(),
          "Error de base de datos", JOptionPane.ERROR_MESSAGE);
    }
  }

  public void listar()
  {
    try
    {
      List<Cliente> clientes = clienteDAO.listar(vista.obtenerBusqueda());
      vista.mostrarClientes(clientes);
    }
    catch (SQLException excepcion)
    {
      vista.mostrarMensaje("Error al consultar los clientes: " + excepcion.getMessage(),
          "Error de base de datos", JOptionPane.ERROR_MESSAGE);
    }
  }
}
