package br.com.projetosorteio.backend.service;

import br.com.projetosorteio.backend.entity.Sessao;
import br.com.projetosorteio.backend.entity.Sorteio;
import br.com.projetosorteio.backend.repository.SessaoRepository;
import br.com.projetosorteio.backend.repository.SorteioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras de negócio do sorteio.
 * Os repositórios são substituídos por mocks (Mockito): nenhum teste acessa o banco.
 */
@ExtendWith(MockitoExtension.class)
class SessaoServiceTest {

    private static final long USUARIO = 7L;
    private static final long ID_SESSAO = 1L;

    @Mock
    private SessaoRepository sessaoRepository;

    @Mock
    private SorteioRepository sorteioRepository;

    @InjectMocks
    private SessaoService sessaoService;

    private static Sessao sessao(Integer minimo, Integer maximo) {
        Sessao sessao = new Sessao();
        sessao.setIdSessao(ID_SESSAO);
        sessao.setIdUsuario(USUARIO);
        sessao.setNumeroMinimo(minimo);
        sessao.setNumeroMaximo(maximo);
        return sessao;
    }

    @Test
    @DisplayName("1. Não cria sessão quando o mínimo é maior ou igual ao máximo")
    void criarRejeitaMinimoMaiorOuIgualAoMaximo() {
        Sessao invalida = sessao(10, 10);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> sessaoService.criar(invalida, USUARIO));

        assertEquals("O número mínimo deve ser menor que o número máximo", erro.getMessage());
        verify(sessaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("2. Não cria sessão quando falta o número mínimo ou máximo")
    void criarRejeitaLimitesNulos() {
        Sessao semMinimo = sessao(null, 10);

        assertThrows(IllegalArgumentException.class, () -> sessaoService.criar(semMinimo, USUARIO));
        verify(sessaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("3. Cria sessão ligada ao usuário logado e calcula o total de números possíveis")
    void criarAssociaUsuarioEPreencheTotais() {
        Sessao nova = new Sessao();
        nova.setNumeroMinimo(1);
        nova.setNumeroMaximo(10);
        when(sessaoRepository.save(any(Sessao.class))).thenAnswer(chamada -> {
            Sessao salva = chamada.getArgument(0);
            salva.setIdSessao(ID_SESSAO);
            return salva;
        });
        when(sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(ID_SESSAO)).thenReturn(List.of());

        Sessao criada = sessaoService.criar(nova, USUARIO);

        assertEquals(USUARIO, criada.getIdUsuario());
        assertEquals(10, criada.getTotalPossiveis());
        assertEquals(0, criada.getTotalSorteados());
    }

    @Test
    @DisplayName("4. Sorteia o único número que ainda não saiu no intervalo")
    void sortearNaoRepeteNumeros() {
        when(sessaoRepository.findByIdSessaoAndIdUsuario(ID_SESSAO, USUARIO)).thenReturn(Optional.of(sessao(1, 5)));
        when(sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(ID_SESSAO)).thenReturn(List.of(
                new Sorteio(ID_SESSAO, 1), new Sorteio(ID_SESSAO, 2),
                new Sorteio(ID_SESSAO, 3), new Sorteio(ID_SESSAO, 4)));
        when(sorteioRepository.save(any(Sorteio.class))).thenAnswer(chamada -> chamada.getArgument(0));

        // O sorteio é aleatório: repete 50 vezes para garantir que nunca sai um número já sorteado
        for (int i = 0; i < 50; i++) {
            Sorteio sorteio = sessaoService.sortear(ID_SESSAO, USUARIO);
            assertEquals(5, sorteio.getNumeroSorteado());
            assertEquals(ID_SESSAO, sorteio.getIdSessao());
        }
    }

    @Test
    @DisplayName("5. Não sorteia quando todos os números do intervalo já saíram")
    void sortearFalhaQuandoIntervaloEsgotado() {
        when(sessaoRepository.findByIdSessaoAndIdUsuario(ID_SESSAO, USUARIO)).thenReturn(Optional.of(sessao(1, 3)));
        when(sorteioRepository.findByIdSessaoOrderByIdSorteioAsc(ID_SESSAO)).thenReturn(List.of(
                new Sorteio(ID_SESSAO, 1), new Sorteio(ID_SESSAO, 2), new Sorteio(ID_SESSAO, 3)));

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> sessaoService.sortear(ID_SESSAO, USUARIO));

        assertEquals("Todos os números deste intervalo já foram sorteados", erro.getMessage());
        verify(sorteioRepository, never()).save(any());
    }

    @Test
    @DisplayName("6. Um usuário não acessa a sessão de outro usuário")
    void buscarSessaoDeOutroUsuarioFalha() {
        long outroUsuario = 99L;
        when(sessaoRepository.findByIdSessaoAndIdUsuario(ID_SESSAO, outroUsuario)).thenReturn(Optional.empty());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> sessaoService.buscar(ID_SESSAO, outroUsuario));

        assertEquals("Sessão não encontrada", erro.getMessage());
    }

    @Test
    @DisplayName("7. Resetar apaga os números sorteados da sessão")
    void resetarApagaSorteiosDaSessao() {
        when(sessaoRepository.findByIdSessaoAndIdUsuario(ID_SESSAO, USUARIO)).thenReturn(Optional.of(sessao(1, 10)));

        sessaoService.resetar(ID_SESSAO, USUARIO);

        verify(sorteioRepository).deleteByIdSessao(ID_SESSAO);
    }
}
