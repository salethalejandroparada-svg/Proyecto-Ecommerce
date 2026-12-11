package co.sena.ecommerce.service;

import co.sena.ecommerce.dao.UserDAO;
import co.sena.ecommerce.model.User;

import java.sql.SQLException;
import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserDAO userDAO = new UserDAO();

    @Override
    public UserDetails loadUserByUsername(String correo)
            throws UsernameNotFoundException {

        String correoNormalizado =
                correo.trim().toLowerCase(Locale.ROOT);

        try {
            User usuario = userDAO.findByEmail(correoNormalizado)
                    .orElseThrow(() ->
                            new UsernameNotFoundException(
                                    "Credenciales incorrectas"));

            return org.springframework.security.core.userdetails.User
                    .withUsername(usuario.getCorreo())
                    .password(usuario.getContrasena())
                    .roles(usuario.getRol())
                    .build();

        } catch (SQLException e) {
            throw new InternalAuthenticationServiceException(
                    "Error al consultar el usuario", e);
        }
    }
}