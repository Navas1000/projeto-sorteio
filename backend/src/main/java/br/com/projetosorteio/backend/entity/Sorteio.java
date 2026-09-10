package br.com.projetosorteio.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "sorteio")
public class Sorteio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "id_sorteio") private Long idSorteio;
    @Column(name = "id_sessao", nullable = false) private Long idSessao;
    @Column(name = "numero_sorteado", nullable = false) private Integer numeroSorteado;
    public Sorteio() { }
    public Sorteio(Long idSessao, Integer numeroSorteado) { this.idSessao = idSessao; this.numeroSorteado = numeroSorteado; }
    public Long getIdSorteio() { return idSorteio; }
    public Long getIdSessao() { return idSessao; }
    public Integer getNumeroSorteado() { return numeroSorteado; }
}