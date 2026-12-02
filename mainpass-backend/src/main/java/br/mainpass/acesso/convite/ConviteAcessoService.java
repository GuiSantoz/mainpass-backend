package br.mainpass.acesso.convite;

import br.mainpass.acesso.ambiente.Ambiente;
import br.mainpass.acesso.ambiente.AmbienteRepository;
import br.mainpass.acesso.convite.ConviteValidacaoService.Motivo;
import br.mainpass.acesso.registro.MotivoRecusa;
import br.mainpass.acesso.registro.RegistroAcesso;
import br.mainpass.acesso.registro.RegistroAcessoRepository;
import br.mainpass.acesso.registro.ResultadoAcesso;
import br.mainpass.acesso.usuario.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConviteAcessoService {
    public record Resultado(boolean permitido, Motivo motivo, Usuario convidado, Convite convite,
                            RegistroAcesso registro) {}

    private final ConviteValidacaoService validacao;
    private final RegistroAcessoRepository registros;
    private final AmbienteRepository ambientes;

    public ConviteAcessoService(ConviteValidacaoService validacao, RegistroAcessoRepository registros,
                                AmbienteRepository ambientes) {
        this.validacao = validacao;
        this.registros = registros;
        this.ambientes = ambientes;
    }

    public boolean ehTokenDeConvite(String token) {
        return validacao.ehTokenDeConvite(token);
    }

    @Transactional
    public Resultado validarERegistrar(String token, Long ambienteId, Usuario operador) {
        var validado = validacao.validar(token, ambienteId);
        Ambiente ambiente = ambienteId == null ? null : ambientes.findById(ambienteId).orElse(null);
        RegistroAcesso registro = new RegistroAcesso();
        registro.setUsuario(validado.convidado());
        registro.setAmbiente(ambiente);
        registro.setOperador(operador);
        registro.setResultado(validado.permitido() ? ResultadoAcesso.AUTORIZADO
                : validado.motivo() == Motivo.TOKEN_INVALIDO ? ResultadoAcesso.CODIGO_INVALIDO
                : ResultadoAcesso.RECUSADO);
        registro.setMotivo(validado.permitido() ? null : mapearMotivo(validado.motivo()));
        registros.save(registro);
        return new Resultado(validado.permitido(), validado.motivo(), validado.convidado(),
                validado.convite(), registro);
    }

    private MotivoRecusa mapearMotivo(Motivo motivo) {
        return switch (motivo) {
            case TOKEN_INVALIDO -> MotivoRecusa.NAO_ENCONTRADO;
            case PENDENTE_APROVACAO -> MotivoRecusa.PENDENTE_APROVACAO;
            case RECUSADO -> MotivoRecusa.RECUSADO;
            case CANCELADO -> MotivoRecusa.CANCELADO;
            case JA_UTILIZADO -> MotivoRecusa.JA_UTILIZADO;
            case EXPIRADO -> MotivoRecusa.EXPIRADO;
            case AINDA_NAO_VALIDO -> MotivoRecusa.AINDA_NAO_VALIDO;
            case AMBIENTE_NAO_AUTORIZADO -> MotivoRecusa.AMBIENTE_NAO_AUTORIZADO;
            case AMBIENTE_INATIVO -> MotivoRecusa.AMBIENTE_INATIVO;
            case USUARIO_INATIVO -> MotivoRecusa.USUARIO_INATIVO;
        };
    }
}
