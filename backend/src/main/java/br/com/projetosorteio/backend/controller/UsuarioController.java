package br.com.projetosorteio.backend.controller;

import br.com.projetosorteio.backend.entity.Usuario;
import br.com.projetosorteio.backend.service.UsuarioService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class UsuarioController {
    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) { this.usuarioService = usuarioService; }

    @PostMapping("/cadastro")
    public ResponseEntity<?> cadastrar(@RequestBody Usuario usuario) {
        if (usuario.getEmail() == null || usuario.getEmail().isBlank() || usuario.getSenha() == null || usuario.getSenha().isBlank())
            return ResponseEntity.badRequest().body(Map.of("mensagem", "E-mail e senha são obrigatórios"));
        if (usuarioService.buscarPorEmail(usuario.getEmail()).isPresent())
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensagem", "Este e-mail já está cadastrado"));
        Usuario salvo = usuarioService.cadastrar(usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("idUsuario", salvo.getIdUsuario(), "email", salvo.getEmail()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Usuario usuario, HttpSession sessaoHttp) {
        return usuarioService.buscarPorEmail(usuario.getEmail()).filter(u -> u.getSenha().equals(usuario.getSenha())).map(u -> {
            sessaoHttp.setAttribute("idUsuario", u.getIdUsuario());
            return ResponseEntity.ok(Map.of("idUsuario", u.getIdUsuario(), "email", u.getEmail()));
        }).orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", "E-mail ou senha incorretos")));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpSession sessaoHttp) { sessaoHttp.invalidate(); }
}