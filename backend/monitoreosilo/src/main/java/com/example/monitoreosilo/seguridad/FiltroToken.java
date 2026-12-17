package com.example.monitoreosilo.seguridad;
import com.example.monitoreosilo.repository.UsuarioRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
@Component
public class FiltroToken extends OncePerRequestFilter {
    private final SesionesApi sesiones;
    private final UsuarioRepository usuarios;
    public FiltroToken(SesionesApi sesiones, UsuarioRepository usuarios) {
        this.sesiones = sesiones; this.usuarios = usuarios;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera != null && cabecera.startsWith("Bearer ")) {
            Long id = sesiones.identificar(cabecera.substring(7));
            if (id != null) usuarios.findById(id).ifPresent(usuario -> {
                if (usuario.habilitado() && id.equals(sesiones.identificar(cabecera.substring(7)))) {
                    var auth = new UsernamePasswordAuthenticationToken(usuario.getId(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())));
                    var contexto = SecurityContextHolder.createEmptyContext();
                    contexto.setAuthentication(auth); SecurityContextHolder.setContext(contexto);
                }
            });
        }
        chain.doFilter(request, response);
    }
}
