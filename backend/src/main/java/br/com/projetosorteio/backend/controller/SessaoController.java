package br.com.projetosorteio.backend.controller;

import br.com.projetosorteio.backend.entity.Sessao;
import br.com.projetosorteio.backend.service.SessaoService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/sessoes")
public class SessaoController {
    private final SessaoService sessaoService;
    public SessaoController(SessaoService sessaoService) { this.sessaoService = sessaoService; }

    @PostMapping
    public ResponseEntity<?> criar(@RequestBody Sessao sessao, HttpSession http) { Long usuario = usuario(http); return usuario == null ? naoAutorizado() : ResponseEntity.status(HttpStatus.CREATED).body(sessaoService.criar(sessao, usuario)); }
    @GetMapping("/{id}")
    public ResponseEntity<?> buscar(@PathVariable Long id, HttpSession http) { Long usuario = usuario(http); return usuario == null ? naoAutorizado() : ResponseEntity.ok(sessaoService.buscar(id, usuario)); }
    @PostMapping("/{id}/sortear")
    public ResponseEntity<?> sortear(@PathVariable Long id, HttpSession http) { Long usuario = usuario(http); return usuario == null ? naoAutorizado() : ResponseEntity.status(HttpStatus.CREATED).body(sessaoService.sortear(id, usuario)); }
    @GetMapping("/{id}/sorteios")
    public ResponseEntity<?> listarSorteios(@PathVariable Long id, HttpSession http) { Long usuario = usuario(http); return usuario == null ? naoAutorizado() : ResponseEntity.ok(sessaoService.listarSorteios(id, usuario)); }
    @DeleteMapping("/{id}/sorteios")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetar(@PathVariable Long id, HttpSession http) { Long usuario = usuario(http); if (usuario == null) throw new IllegalStateException("Sessão expirada. Faça login novamente"); sessaoService.resetar(id, usuario); }

    private Long usuario(HttpSession http) { Object id = http.getAttribute("idUsuario"); return id instanceof Long ? (Long) id : null; }
    private ResponseEntity<Map<String, String>> naoAutorizado() { return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", "Sessão expirada. Faça login novamente")); }
}