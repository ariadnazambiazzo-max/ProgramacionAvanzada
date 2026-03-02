package controlador;


import dao.UsuarioDAO;
import modelo.Response;
import modelo.Usuario;
import org.mindrot.jbcrypt.BCrypt;

public class UsuarioControlador {

	
	private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public Response<Usuario> crearUsuario(Usuario u) {
        return usuarioDAO.create(u);
    }

    public Response<Usuario> obtenerUsuario(int id) {
        return usuarioDAO.read(id);
    }

    public Response<Usuario> actualizarUsuario(Usuario u) {
        return usuarioDAO.update(u);
    }

    public Response<Usuario> eliminarUsuario(int id) {
        return usuarioDAO.delete(id);
    }

    public Response<Usuario> listarUsuarios() {
        return usuarioDAO.readAll();
    }
    
     //Login seguro
    public Response<Usuario> login(String nombre, String contrasenia) {
        Usuario usuario = usuarioDAO.findByNombre(nombre);
        if (usuario == null) return new Response<>(false, "404", "Usuario no encontrado", (Usuario)null);

        boolean passwordCorrecta = BCrypt.checkpw(contrasenia, usuario.getContrasenia());
        if (!passwordCorrecta) return new Response<>(false, "401", "Contraseña incorrecta", (Usuario)null);

        return new Response<>(true, "200", "Login exitoso", usuario);
    }
}
