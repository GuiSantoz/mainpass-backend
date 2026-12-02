package br.mainpass.acesso.convite;

import br.mainpass.acesso.ambiente.Ambiente;
import br.mainpass.acesso.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "convites")
public class Convite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "morador_id", nullable = false)
    private Usuario morador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "convidado_id", nullable = false)
    private Usuario convidado;

    // V11 permite convite sem ambiente fixo; o ambiente da leitura continua obrigatorio.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ambiente_id")
    private Ambiente ambiente;

    @Column(name = "data_inicio", nullable = false)
    private Instant dataInicio;
    @Column(name = "data_fim", nullable = false)
    private Instant dataFim;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusConvite status = StatusConvite.PENDENTE_APROVACAO;
    @Column(nullable = false)
    private int usos;
    @Column(name = "usos_max", nullable = false)
    private int usosMax;
    @Column(length = 255)
    private String observacao;
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;
    @Column(name = "cancelado_em")
    private Instant canceladoEm;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decidido_por_id")
    private Usuario decididoPor;
    @Column(name = "decidido_em")
    private Instant decididoEm;
    @Column(name = "motivo_recusa", length = 255)
    private String motivoRecusa;

    protected Convite() {}

    public Convite(Usuario morador, Usuario convidado, Ambiente ambiente,
                   Instant dataInicio, Instant dataFim, int usosMax, String observacao) {
        this.morador = morador;
        this.convidado = convidado;
        this.ambiente = ambiente;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.usosMax = usosMax;
        this.observacao = observacao;
    }

    @PrePersist
    void aoCriar() {
        if (criadoEm == null) criadoEm = Instant.now();
    }

    public StatusConvite statusEfetivo(Instant agora) {
        if ((status == StatusConvite.ATIVO || status == StatusConvite.PENDENTE_APROVACAO)
                && !agora.isBefore(dataFim)) {
            return StatusConvite.EXPIRADO;
        }
        return status;
    }

    public void registrarUso() {
        usos++;
        if (usos >= usosMax) status = StatusConvite.UTILIZADO;
    }

    public void aprovar(Usuario porteiro, Instant agora) {
        status = StatusConvite.ATIVO;
        decididoPor = porteiro;
        decididoEm = agora;
        motivoRecusa = null;
    }

    public void recusar(Usuario porteiro, String motivo, Instant agora) {
        status = StatusConvite.RECUSADO;
        decididoPor = porteiro;
        decididoEm = agora;
        motivoRecusa = motivo;
    }

    public void cancelar(Instant agora) {
        if (status != StatusConvite.CANCELADO) {
            status = StatusConvite.CANCELADO;
            canceladoEm = agora;
        }
    }

    public void estender(Instant novoFim, int usosAdicionais) {
        dataFim = novoFim;
        usosMax += usosAdicionais;
        if ((status == StatusConvite.UTILIZADO || status == StatusConvite.EXPIRADO) && usos < usosMax) {
            status = StatusConvite.ATIVO;
        }
    }

    public Long getId() { return id; }
    public Usuario getMorador() { return morador; }
    public Usuario getConvidado() { return convidado; }
    public Ambiente getAmbiente() { return ambiente; }
    public Instant getDataInicio() { return dataInicio; }
    public Instant getDataFim() { return dataFim; }
    public StatusConvite getStatus() { return status; }
    public int getUsos() { return usos; }
    public int getUsosMax() { return usosMax; }
    public String getObservacao() { return observacao; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getCanceladoEm() { return canceladoEm; }
    public Usuario getDecididoPor() { return decididoPor; }
    public Instant getDecididoEm() { return decididoEm; }
    public String getMotivoRecusa() { return motivoRecusa; }
}
