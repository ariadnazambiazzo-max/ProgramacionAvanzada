package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import modelo.Empleado;
import modelo.Gerente;
import modelo.Response;
import modelo.Usuario;
import org.mindrot.jbcrypt.BCrypt;

public class UsuarioDAO extends BaseDAO<Usuario> {

    public UsuarioDAO() {
        super();
    }

    @Override
    public Response<Usuario> create(Usuario u) {
        String sql = "INSERT INTO usuario (nombre, contrasenia, tipo, dni) VALUES (?, ?, ?, ?)";

    try (Connection conn = getConnection();
     PreparedStatement stmt = conn.prepareStatement(sql)) {

    // hashear contraseña
    String hash = BCrypt.hashpw(u.getContrasenia(), BCrypt.gensalt(12));

    stmt.setString(1, u.getNombre());
    stmt.setString(2, hash); // guardamos el hash
    stmt.setString(3, u.getTipo().name()); // convertimos enum a String
    stmt.setInt(4, u.getDni());

    stmt.executeUpdate();

    u.setContrasenia(hash); // actualizar objeto en memoria

    return new Response<>(true, "201", "Usuario creado", u);

} catch (SQLException e) {
    return new Response<>(false, "500", e.getMessage(), (Usuario)null);
}
    }

    @Override
    public Response<Usuario> read(int id) {
        String sql = "SELECT * FROM usuario WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Usuario u = mapResultSet(rs);
                return new Response<>(true, "200", "Usuario encontrado", u);
            }
            return new Response<>(false, "404", "Usuario no encontrado", (Usuario)null);

        } catch (SQLException e) {
            return new Response<>(false, "500", e.getMessage(), (Usuario)null);
        }
    }

    @Override
    public Response<Usuario> update(Usuario u) {
        String sql = "UPDATE usuario SET nombre = ?, contrasenia = ?, tipo = ?, dni = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String hash = u.getContrasenia();
            if (hash != null && !hash.startsWith("$2a$")) {
                hash = BCrypt.hashpw(hash, BCrypt.gensalt(12));
            }

            stmt.setString(1, u.getNombre());
            stmt.setString(2, hash);
            stmt.setString(3, u.getTipo().name());
            stmt.setInt(4, u.getDni());
            stmt.setInt(5, u.getId());

            int filas = stmt.executeUpdate();
            if (filas > 0) {
                u.setContrasenia(hash);
                return new Response<>(true, "200", "Usuario actualizado", u);
            } else {
                return new Response<>(false, "404", "Usuario no encontrado", (Usuario)null);
            }

        } catch (SQLException e) {
            return new Response<>(false, "500", e.getMessage(), (Usuario)null);
        }
    }

    @Override
public Response<Usuario> delete(int id) {

    String sqlRelaciones = "DELETE FROM obra_empleado WHERE empleado_id = ?";
    String sqlEmpleado = "DELETE FROM usuario WHERE id = ?";

    try (Connection conn = getConnection()) {

        //Borrar relaciones
        try (PreparedStatement stmtRel = conn.prepareStatement(sqlRelaciones)) {
            stmtRel.setInt(1, id);
            stmtRel.executeUpdate();
        }

        // Borrar empleado
        try (PreparedStatement stmtEmp = conn.prepareStatement(sqlEmpleado)) {
            stmtEmp.setInt(1, id);
            int filas = stmtEmp.executeUpdate();

            if (filas > 0) {
                return new Response<>(true, "200", "Empleado eliminado correctamente", (Usuario)null);
            } else {
                return new Response<>(false, "404", "Empleado no encontrado", (Usuario)null);
            }
        }

    } catch (SQLException e) {
        return new Response<>(false, "500", e.getMessage(), (Usuario)null);
    }
}

    @Override
    public Response<Usuario> readAll() {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT * FROM usuario";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Usuario u = construirUsuarioDesdeResultSet(rs);
                lista.add(u);
            }

            return new Response<>(true, "200", "Usuarios obtenidos", lista);

        } catch (SQLException e) {
            return new Response<>(false, "500", e.getMessage());
        }
    }

    private Usuario construirUsuarioDesdeResultSet(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        Usuario u;
        if ("Gerente".equalsIgnoreCase(tipo)) {
            u = new Gerente();
        } else if ("Empleado".equalsIgnoreCase(tipo)) {
            u = new Empleado();
        } else {
            u = new Usuario();
        }
        u.setId(rs.getInt("id"));
        u.setNombre(rs.getString("nombre"));
        u.setContrasenia(rs.getString("contrasenia"));
        u.setDni(rs.getInt("dni"));
        
        String tipoString = rs.getString("tipo");

    try {
        u.setTipo(Usuario.Tipo.valueOf(tipoString.toUpperCase()));
    } catch (Exception e) {
        u.setTipo(Usuario.Tipo.EMPLEADO); // default
    }
        return u;
    }

 // Leer solo empleados
    public Response<List<Usuario>> readEmpleados() {
        List<Usuario> empleados = new ArrayList<>();
        String sql = "SELECT * FROM usuario WHERE tipo = 'EMPLEADO'";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Usuario u = new Usuario();
                u.setId(rs.getInt("id"));
                u.setNombre(rs.getString("nombre"));
                u.setContrasenia(rs.getString("contrasenia"));
                u.setDni(rs.getInt("dni"));
                
                
            String tipoStr = rs.getString("tipo");
            try {
                u.setTipo(Usuario.Tipo.valueOf(tipoStr.toUpperCase()));
            } catch (Exception e) {
                u.setTipo(Usuario.Tipo.EMPLEADO); 
            }
   
                empleados.add(u);
            }

            return new Response<List<Usuario>>(true, "200", "Empleados obtenidos", empleados);

        } catch (SQLException e) {
            return new Response<List<Usuario>>(false, "500", "Error al leer empleados: " + e.getMessage(), empleados);
        }
    }
    
     // buscar por nombre (para login)
    public Usuario findByNombre(String nombre) {
        String sql = "SELECT * FROM usuario WHERE nombre = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, nombre);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSet(rs);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // Mapear ResultSet a Usuario
    private Usuario mapResultSet(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String nombre = rs.getString("nombre");
        String contrasenia = rs.getString("contrasenia");
        int dni = rs.getInt("dni");
        String tipoStr = rs.getString("tipo");

        Usuario.Tipo tipoEnum = Usuario.parseTipo(tipoStr);

        return new Usuario(id, nombre, contrasenia, dni, tipoEnum);
    }


}