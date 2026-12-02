package br.mainpass.acesso.convite;

import br.mainpass.acesso.ambiente.Ambiente;
import br.mainpass.acesso.ambiente.AmbienteRepository;
import br.mainpass.acesso.usuario.Usuario;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConviteValidacaoService {
    public enum Motivo {
        TOKEN_INVALIDO, PENDENTE_APROVACAO, RECUSADO, CANCELADO,
        JA_UTILIZADO, EXPIRADO, AINDA_NAO_VALIDO, AMBIENTE_NAO_AUTORIZADO,
        AMBIENTE_INATIVO, USUARIO_INATIVO
    }

    public record Resultado(boolean permitido, Motivo motivo, Convite convite, Usuario convidado) {
        static Resultado negado(Motivo motivo, Convite convite) {
            return new Resultado(false, motivo, convite, convite == null ? null : convite.getConvidado());
        }
    }

    private final ConviteRepository convites;
    private final ConviteTokenService tokens;
    private final AmbienteRepository ambientes;

    public ConviteValidacaoService(ConviteRepository convites, ConviteTokenService tokens,
                                   AmbienteRepository ambientes) {
        this.convites = convites;
        this.tokens = tokens;
        this.ambientes = ambientes;
    }

    public boolean ehTokenDeConvite(String token) {
        return token != null && token.trim().startsWith("MPC.");
    }

    @Transactional
    public Resultado validar(String token, Long ambienteId) {
        var id = tokens.verificar(token);
        if (id.isEmpty()) return Resultado.negado(Motivo.TOKEN_INVALIDO, null);
        Convite convite = convites.findByIdForUpdate(id.get()).orElse(null);
        if (convite == null) return Resultado.negado(Motivo.TOKEN_INVALIDO, null);

        Instant agora = Instant.now();
        Motivo estado = switch (convite.statusEfetivo(agora)) {
            case PENDENTE_APROVACAO -> Motivo.PENDENTE_APROVACAO;
            case RECUSADO -> Motivo.RECUSADO;
            case CANCELADO -> Motivo.CANCELADO;
            case UTILIZADO -> Motivo.JA_UTILIZADO;
            case EXPIRADO -> Motivo.EXPIRADO;
            case ATIVO -> null;
        };
        if (estado != null) return Resultado.negado(estado, convite);
        if (convite.getUsos() >= convite.getUsosMax()) return Resultado.negado(Motivo.JA_UTILIZADO, convite);
        if (agora.isBefore(convite.getDataInicio())) return Resultado.negado(Motivo.AINDA_NAO_VALIDO, convite);
        if (!convite.getConvidado().isAtivo() || !convite.getMorador().isAtivo()) {
            return Resultado.negado(Motivo.USUARIO_INATIVO, convite);
        }
        Ambiente ambiente = ambienteId == null ? null : ambientes.findById(ambienteId).orElse(null);
        if (ambiente == null || !ambiente.isAtivo()) return Resultado.negado(Motivo.AMBIENTE_INATIVO, convite);
        if (convite.getAmbiente() != null && !convite.getAmbiente().getId().equals(ambienteId)) {
            return Resultado.negado(Motivo.AMBIENTE_NAO_AUTORIZADO, convite);
        }

        // O lock pessimista da consulta permanece ate o registro de acesso ser persistido.
        convite.registrarUso();
        return new Resultado(true, null, convite, convite.getConvidado());
    }
}
