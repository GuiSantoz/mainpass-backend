package br.mainpass.acesso.registro;

import br.mainpass.acesso.ambiente.Ambiente;
import br.mainpass.acesso.ambiente.AmbienteRepository;
import br.mainpass.acesso.common.util.TokenUtil;
import br.mainpass.acesso.convite.ConviteAcessoService;
import br.mainpass.acesso.permissao.PermissaoAcessoRepository;
import br.mainpass.acesso.qrcode.QrCode;
import br.mainpass.acesso.qrcode.QrCodeRepository;
import br.mainpass.acesso.qrcode.StatusQrCode;
import br.mainpass.acesso.registro.dto.ValidarAcessoResponse;
import br.mainpass.acesso.usuario.Perfil;
import br.mainpass.acesso.usuario.Usuario;
import br.mainpass.acesso.usuario.UsuarioRepository;
import java.time.Instant;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistroAcessoService {
 private final RegistroAcessoRepository registros;
 private final QrCodeRepository qrs;
 private final UsuarioRepository usuarios;
 private final AmbienteRepository ambientes;
 private final PermissaoAcessoRepository permissoes;
 private final ConviteAcessoService conviteAcesso;

 public RegistroAcessoService(RegistroAcessoRepository registros, QrCodeRepository qrs,
                              UsuarioRepository usuarios, AmbienteRepository ambientes,
                              PermissaoAcessoRepository permissoes, ConviteAcessoService conviteAcesso) {
  this.registros = registros;
  this.qrs = qrs;
  this.usuarios = usuarios;
  this.ambientes = ambientes;
  this.permissoes = permissoes;
  this.conviteAcesso = conviteAcesso;
 }

 @Transactional
 public ValidarAcessoResponse validar(String token, Long ambienteId, String emailOperador) {
  Usuario operador = usuarios.findByEmail(emailOperador)
          .filter(Usuario::isAtivo)
          .filter(u -> u.getPerfil() == Perfil.OPERADOR || u.getPerfil() == Perfil.ADMIN)
          .orElseThrow(() -> new AccessDeniedException("Operador sem permissao de acesso"));
  String codigo = token.trim();
  if (conviteAcesso.ehTokenDeConvite(codigo)) {
   var resultado = conviteAcesso.validarERegistrar(codigo, ambienteId, operador);
   return new ValidarAcessoResponse(resultado.registro().getResultado(),
           resultado.registro().getMotivo(),
           resultado.permitido() ? resultado.convidado().getNome() : null);
  }

  Ambiente ambiente = ambientes.findById(ambienteId).orElse(null);
  QrCode qr = qrs.findByTokenHash(TokenUtil.sha256Hex(codigo)).orElse(null);
  RegistroAcesso registro = new RegistroAcesso();
  registro.setOperador(operador);
  registro.setAmbiente(ambiente);
  if (qr == null) {
   return registrar(registro, ResultadoAcesso.CODIGO_INVALIDO, MotivoRecusa.NAO_ENCONTRADO, null);
  }

  registro.setQrCode(qr);
  registro.setUsuario(qr.getUsuario());
  Instant agora = Instant.now();
  MotivoRecusa motivo = verificarQr(qr, ambiente, ambienteId, agora);
  if (motivo == null && qrs.atualizarStatus(qr.getId(), StatusQrCode.ATIVO,
          StatusQrCode.UTILIZADO, agora) == 0) {
   motivo = MotivoRecusa.JA_UTILIZADO;
  }
  return motivo == null
          ? registrar(registro, ResultadoAcesso.AUTORIZADO, null, qr.getUsuario().getNome())
          : registrar(registro, ResultadoAcesso.RECUSADO, motivo, null);
 }

 private MotivoRecusa verificarQr(QrCode qr, Ambiente ambiente, Long ambienteId, Instant agora) {
  if (qr.getStatus() == StatusQrCode.UTILIZADO) return MotivoRecusa.JA_UTILIZADO;
  if (qr.getStatus() == StatusQrCode.REVOGADO) return MotivoRecusa.REVOGADO;
  if (qr.getStatus() == StatusQrCode.EXPIRADO || !agora.isBefore(qr.getExpiraEm())) {
   if (qr.getStatus() == StatusQrCode.ATIVO) {
    // Atualizacao condicional evita sobrescrever um uso ou uma revogacao concorrente.
    qrs.atualizarStatus(qr.getId(), StatusQrCode.ATIVO, StatusQrCode.EXPIRADO, null);
   }
   return MotivoRecusa.EXPIRADO;
  }
  if (!qr.getUsuario().isAtivo()) return MotivoRecusa.USUARIO_INATIVO;
  if (ambiente == null || !ambiente.isAtivo()) return MotivoRecusa.AMBIENTE_INATIVO;
  if (!qr.getAmbiente().getId().equals(ambienteId)) return MotivoRecusa.AMBIENTE_DIFERENTE;
  boolean permitido = permissoes.findByUsuarioIdAndAmbienteId(qr.getUsuario().getId(), ambienteId)
          .filter(p -> p.vigenteEm(agora)).isPresent();
  return permitido ? null : MotivoRecusa.SEM_PERMISSAO;
 }

 private ValidarAcessoResponse registrar(RegistroAcesso registro, ResultadoAcesso resultado,
                                         MotivoRecusa motivo, String nomeUsuario) {
  registro.setResultado(resultado);
  registro.setMotivo(motivo);
  registros.save(registro);
  return new ValidarAcessoResponse(resultado, motivo, nomeUsuario);
 }
}
