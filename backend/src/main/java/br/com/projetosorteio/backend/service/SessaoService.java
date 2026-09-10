package br.com.projetosorteio.backend.service;

import br.com.projetosorteio.backend.entity.Sessao;
import br.com.projetosorteio.backend.entity.Sorteio;
import br.com.projetosorteio.backend.repository.SessaoRepository;
import br.com.projetosorteio.backend.repository.SorteioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class SessaoService {
    private final SessaoRepository sessaoRepository;
    private final SorteioRepository sorteioRepository;
    public SessaoService(SessaoRepository sessaoRepository, SorteioRepository sorteioRepository) { this.sessaoRepository = sessaoRepository; this.sorteioRepository = sorteioRepository; }

    public Sessao criar(Sessao sessao, Long idUsuario) {
        if (sessao.getNumeroMinimo() == null || sessao.getNumeroMaximo() == null || sessao.getNumeroMinimo() >= sessao.getNumeroMaximo()) throw new IllegalArgumentException("O número mínimo deve ser menor que o número máximo");
        sessao.setIdUsuario(idUsuario);
        return preencherTotais(sessaoRepository.save(sessao));
    }
    public Sessao buscar(Long id, Long usuario) { return preencherTotais(sessaoDoUsuario(id, usuario)); }
    @Transactional
    public Sorteio sortear(Long id, Long usuario) {
        Sessao sessao = sessaoDoUsuario(id, usuario);
        List<Sorteio> existentes = sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(id);
        long total = (long) sessao.getNumeroMaximo() - sessao.getNumeroMinimo() + 1;
        if (existentes.size() >= total) throw new IllegalStateException("Todos os números deste intervalo já foram sorteados");
        Set<Integer> usados = existentes.stream().map(Sorteio::getNumeroSorteado).collect(Collectors.toSet());
        int numero;
        do { numero = ThreadLocalRandom.current().nextInt(sessao.getNumeroMinimo(), sessao.getNumeroMaximo() + 1); } while (usados.contains(numero));
        return sorteioRepository.save(new Sorteio(id, numero));
    }
    public List<Sorteio> listarSorteios(Long id, Long usuario) { sessaoDoUsuario(id, usuario); return sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(id); }
    @Transactional
    public void resetar(Long id, Long usuario) { sessaoDoUsuario(id, usuario); sorteioRepository.deleteByIdSessao(id); }
    private Sessao preencherTotais(Sessao sessao) {
        sessao.setTotalSorteados(sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(sessao.getIdSessao()).size());
        sessao.setTotalPossiveis((long) sessao.getNumeroMaximo() - sessao.getNumeroMinimo() + 1);
        return sessao;
    }
    private Sessao sessaoDoUsuario(Long id, Long usuario) { return sessaoRepository.findByIdSessaoAndIdUsuario(id, usuario).orElseThrow(() -> new IllegalArgumentException("Sessão não encontrada")); }
}